package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.controller.CheckoutController;
import vn.simmen.dto.CheckoutRequest;
import vn.simmen.entity.Order;
import vn.simmen.entity.OrderViewItem;
import vn.simmen.entity.Product;
import vn.simmen.entity.User;
import vn.simmen.model.CartItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.repository.OrderRepository;
import vn.simmen.repository.OrderViewItemRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.service.CartService;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.OrderCannotCancelException;
import vn.simmen.service.OrderService.OutOfStockException;

@SpringBootTest
class OrderModuleTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderViewItemRepository orderViewItemRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearCounters();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").session(session).with(csrf())
                .param("username", username)
                .param("password", password))
                .andExpect(status().is3xxRedirection());
        return session;
    }

    @Test
    void checkoutShouldRequireAuthAndPreFillUserInfo() throws Exception {
        mockMvc.perform(get("/checkout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        MockHttpSession session = loginAs("thuyen", "123");
        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                .param("productId", "1")
                .param("size", "XL")
                .param("quantity", "2")
                .param("buyNow", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/checkout"));

        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        mockMvc.perform(get("/checkout").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(thuyen.getFullName())))
                .andExpect(content().string(containsString("798.000đ")));
    }

    @Test
    void placeOrderShouldDeductStockQueryViewAndCancelShouldRestoreStock() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        Product p1Before = productRepository.findById(1).orElseThrow();
        int stockBefore = p1Before.getStock();

        MockHttpSession session = loginAs("thuyen", "123");
        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                .param("productId", "1")
                .param("size", "XL")
                .param("quantity", "2"))
                .andExpect(status().is3xxRedirection());

        Integer createdOrderId = null;
        try {
            mockMvc.perform(get("/checkout").session(session))
                    .andExpect(status().isOk());
            String checkoutToken = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            assertNotNull(checkoutToken);

            mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", checkoutToken)
                    .param("receiverName", "Nguyễn Thanh Thuyền Test")
                    .param("receiverPhone", "0909111222")
                    .param("shippingAddress", "123 Nguyễn Trãi, Q1, TP.HCM")
                    .param("note", "Test giao giờ hành chính"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/orders?msg=order_success"));

            ShoppingCart cartAfter = (ShoppingCart) session.getAttribute(CartService.CART_SESSION_KEY);
            assertTrue(cartAfter == null || cartAfter.isEmpty());

            Product p1AfterOrder = productRepository.findById(1).orElseThrow();
            assertEquals(stockBefore - 2, p1AfterOrder.getStock());

            createdOrderId = jdbcTemplate.queryForObject(
                    "SELECT TOP 1 orderId FROM dbo.Orders WHERE userId = ? ORDER BY orderId DESC",
                    Integer.class, thuyen.getUserId());
            assertNotNull(createdOrderId);

            List<OrderViewItem> viewItems = orderViewItemRepository
                    .findByOrderIdAndUserIdOrderByDetailIdAsc(createdOrderId, thuyen.getUserId());
            assertEquals(1, viewItems.size());
            assertEquals("XL", viewItems.get(0).getSize());
            assertEquals(2, viewItems.get(0).getQuantity());
            assertEquals(798000L, viewItems.get(0).getSubTotal());

            mockMvc.perform(get("/orders/" + createdOrderId).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Nguyễn Thanh Thuyền Test")))
                    .andExpect(content().string(containsString("798.000đ")));

            // Verify /orders status filter tabs render & filter by status=0 cleanly
            mockMvc.perform(get("/orders").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("/orders?status=0")))
                    .andExpect(content().string(containsString("/orders?status=1")))
                    .andExpect(content().string(containsString("/orders?status=2")))
                    .andExpect(content().string(containsString("/orders?status=3")));
            mockMvc.perform(get("/orders").param("status", "0").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("#" + createdOrderId)));

            // Customer cancels pending order -> status 3 & stock restored
            mockMvc.perform(post("/orders/" + createdOrderId + "/cancel").session(session).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/orders?msg=cancelled"));

            Order cancelled = orderRepository.findById(createdOrderId).orElseThrow();
            assertEquals(Order.STATUS_CANCELLED, cancelled.getStatus());

            Product p1AfterCancel = productRepository.findById(1).orElseThrow();
            assertEquals(stockBefore, p1AfterCancel.getStock());
        } finally {
            if (createdOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", createdOrderId);
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stockBefore);
        }
    }

    @Test
    void oversellShouldRollbackEntireTransactionIncludingEarlierItems() {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        int stock1Before = productRepository.findById(1).orElseThrow().getStock();
        int stock2Before = productRepository.findById(2).orElseThrow().getStock();
        long ordersBefore = orderRepository.count();

        ShoppingCart cart = new ShoppingCart();
        Product p1 = productRepository.findById(1).orElseThrow();
        Product p2 = productRepository.findById(2).orElseThrow();
        cart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "M", p1.getPrice(), 2, p1.getStock()));
        cart.getItems().add(new CartItem(2, p2.getProductName(), p2.getImage(), "L", p2.getPrice(), 999999, p2.getStock()));

        CheckoutRequest req = new CheckoutRequest();
        req.setReceiverName("Rollback Test");
        req.setReceiverPhone("0901234567");
        req.setShippingAddress("TP.HCM");

        assertThrows(OutOfStockException.class,
                () -> orderService.placeOrder(thuyen.getUserId(), cart, req));

        assertEquals(stock1Before, productRepository.findById(1).orElseThrow().getStock());
        assertEquals(stock2Before, productRepository.findById(2).orElseThrow().getStock());
        assertEquals(ordersBefore, orderRepository.count());
    }

    @Test
    void idorShouldBlockForeignOrderAccessAndNonPendingCancelShouldBeRejected() throws Exception {
        MockHttpSession session = loginAs("thuyen", "123");

        // Order #2 belongs to minhquan (userId=3)
        mockMvc.perform(get("/orders/2").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders?error=not_found"));

        mockMvc.perform(post("/orders/2/cancel").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders?error=not_found"));

        mockMvc.perform(get("/orders/abc").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders?error=not_found"));

        // Non-pending order cannot be cancelled
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        Integer tempOrderId = null;
        int stock1Before = productRepository.findById(1).orElseThrow().getStock();
        try {
            ShoppingCart cart = new ShoppingCart();
            Product p1 = productRepository.findById(1).orElseThrow();
            cart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "M", p1.getPrice(), 1, p1.getStock()));

            CheckoutRequest req = new CheckoutRequest();
            req.setReceiverName("Shipping Status Test");
            req.setReceiverPhone("0901234567");
            req.setShippingAddress("Hà Nội");

            Order created = orderService.placeOrder(thuyen.getUserId(), cart, req);
            tempOrderId = created.getOrderId();

            jdbcTemplate.update("UPDATE dbo.Orders SET status = 1 WHERE orderId = ?", tempOrderId);

            final Integer idForLambda = tempOrderId;
            assertThrows(OrderCannotCancelException.class,
                    () -> orderService.cancelOrderByCustomer(idForLambda, thuyen.getUserId()));

            mockMvc.perform(post("/orders/" + tempOrderId + "/cancel").session(session).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/orders/" + tempOrderId + "?error=cannot_cancel"));
        } finally {
            if (tempOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", tempOrderId);
                jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = stock + 1 WHERE productId = 1 AND size = 'M'");
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stock1Before);
        }
    }

    @Test
    void duplicateOrMissingCheckoutTokenShouldNotCreateDuplicateOrder() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        int stockBefore = productRepository.findById(1).orElseThrow().getStock();
        Integer variantBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'",
                Integer.class);
        long ordersBefore = orderRepository.count();
        Integer createdOrderId = null;

        try {
            MockHttpSession session = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "1")
                    .param("size", "M")
                    .param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());

            // 1. Missing token is rejected without creating order
            mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("receiverName", "Missing Token")
                    .param("receiverPhone", "0909111222")
                    .param("shippingAddress", "123 Nguyễn Trãi, TP.HCM"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/checkout"));
            assertEquals(ordersBefore, orderRepository.count());

            // 2. Valid token from GET /checkout creates exactly 1 order
            mockMvc.perform(get("/checkout").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("name=\"checkoutToken\"")));
            String checkoutToken = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            assertNotNull(checkoutToken);

            mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", checkoutToken)
                    .param("receiverName", "Idempotent Buyer")
                    .param("receiverPhone", "0909111222")
                    .param("shippingAddress", "123 Nguyễn Trãi, TP.HCM"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/orders?msg=order_success"));

            createdOrderId = jdbcTemplate.queryForObject(
                    "SELECT TOP 1 orderId FROM dbo.Orders WHERE userId = ? ORDER BY orderId DESC",
                    Integer.class, thuyen.getUserId());
            assertEquals(ordersBefore + 1, orderRepository.count());
            assertEquals(stockBefore - 1, productRepository.findById(1).orElseThrow().getStock());

            // 3. Re-submit same consumed token (empty cart) redirects safely to /orders?warn=duplicate_submit
            mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", checkoutToken)
                    .param("receiverName", "Idempotent Buyer")
                    .param("receiverPhone", "0909111222")
                    .param("shippingAddress", "123 Nguyễn Trãi, TP.HCM"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/orders?warn=duplicate_submit"));
            assertEquals(ordersBefore + 1, orderRepository.count());

            // 4. Re-submit same consumed token even when cart has items is still rejected
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "1")
                    .param("size", "M")
                    .param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());

            mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", checkoutToken)
                    .param("receiverName", "Replay Token")
                    .param("receiverPhone", "0909111222")
                    .param("shippingAddress", "123 Nguyễn Trãi, TP.HCM"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/checkout"));
            assertEquals(ordersBefore + 1, orderRepository.count());
            assertEquals(stockBefore - 1, productRepository.findById(1).orElseThrow().getStock());
        } finally {
            if (createdOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE linkUrl = ?", "/orders/" + createdOrderId);
                jdbcTemplate.update("DELETE FROM dbo.OrderDetails WHERE orderId = ?", createdOrderId);
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", createdOrderId);
            }
            if (variantBefore != null) {
                jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE productId = 1 AND size = 'M'",
                        variantBefore);
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stockBefore);
        }
    }

    @Test
    void checkoutValidationErrorShouldReissueUsableTokenWithoutCreatingOrder() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        int stockBefore = productRepository.findById(1).orElseThrow().getStock();
        Integer variantBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'",
                Integer.class);
        long ordersBefore = orderRepository.count();
        Integer createdOrderId = null;

        try {
            MockHttpSession session = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "1")
                    .param("size", "M")
                    .param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());

            mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
            String firstToken = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            assertNotNull(firstToken);

            // Invalid phone triggers validation recovery and reissues a fresh token without creating an order
            mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", firstToken)
                    .param("receiverName", "Recovery Buyer")
                    .param("receiverPhone", "invalid-phone")
                    .param("shippingAddress", "123 Nguyễn Trãi, TP.HCM"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("checkout")));
            assertEquals(ordersBefore, orderRepository.count());

            String reissuedToken = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            assertNotNull(reissuedToken);

            // Invalid paymentMethod must fail validation cleanly and reissue checkoutToken
            mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", reissuedToken)
                    .param("receiverName", "Recovery Buyer")
                    .param("receiverPhone", "0909111222")
                    .param("shippingAddress", "123 Nguyễn Trãi, TP.HCM")
                    .param("paymentMethod", "CRYPTO"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Phương thức thanh toán không hợp lệ.")));
            assertEquals(ordersBefore, orderRepository.count());

            String reissuedToken2 = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            assertNotNull(reissuedToken2);

            mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", reissuedToken2)
                    .param("receiverName", "Recovery Buyer")
                    .param("receiverPhone", " 0909111222 ")
                    .param("shippingAddress", "123 Nguyễn Trãi, TP.HCM")
                    .param("paymentMethod", " cod "))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/orders?msg=order_success"));

            createdOrderId = jdbcTemplate.queryForObject(
                    "SELECT TOP 1 orderId FROM dbo.Orders WHERE userId = ? ORDER BY orderId DESC",
                    Integer.class, thuyen.getUserId());
            assertEquals(ordersBefore + 1, orderRepository.count());
        } finally {
            if (createdOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE linkUrl = ?", "/orders/" + createdOrderId);
                jdbcTemplate.update("DELETE FROM dbo.OrderDetails WHERE orderId = ?", createdOrderId);
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", createdOrderId);
            }
            if (variantBefore != null) {
                jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE productId = 1 AND size = 'M'",
                        variantBefore);
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stockBefore);
        }
    }

    @Test
    void concurrentCheckoutLastVariantAndSingleUseVoucherShouldAllowExactlyOneWinner() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        Product p1 = productRepository.findById(1).orElseThrow();
        int stock1Before = p1.getStock();
        Integer variant1Id = jdbcTemplate.queryForObject(
                "SELECT TOP 1 variantId FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'", Integer.class);
        Integer variant1StockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE variantId = ?", Integer.class, variant1Id);

        Product p2 = productRepository.findById(2).orElseThrow();
        int stock2Before = p2.getStock();
        Integer variant2Id = jdbcTemplate.queryForObject(
                "SELECT TOP 1 variantId FROM dbo.ProductVariants WHERE productId = 2 AND size = 'L'", Integer.class);
        Integer variant2StockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE variantId = ?", Integer.class, variant2Id);

        List<Integer> createdOrderIds = Collections.synchronizedList(new ArrayList<>());
        String raceVoucherCode = "RACE1USE";
        Integer raceVoucherId = null;

        try {
            // Part 1: 5 concurrent threads racing for the last 1 unit of variant1
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = 1 WHERE variantId = ?", variant1Id);
            jdbcTemplate.update("UPDATE dbo.Products SET stock = (SELECT COALESCE(SUM(stock), 0) FROM dbo.ProductVariants WHERE productId = 1 AND active = 1) WHERE productId = 1");

            int threads = 5;
            ExecutorService pool1 = Executors.newFixedThreadPool(threads);
            CountDownLatch ready1 = new CountDownLatch(threads);
            CountDownLatch start1 = new CountDownLatch(1);
            AtomicInteger stockWinners = new AtomicInteger();
            AtomicInteger outOfStockLosers = new AtomicInteger();
            List<Throwable> unexpectedErrors1 = Collections.synchronizedList(new ArrayList<>());

            for (int i = 0; i < threads; i++) {
                pool1.submit(() -> {
                    ready1.countDown();
                    try {
                        start1.await();
                        ShoppingCart cart = new ShoppingCart();
                        cart.getItems().add(new CartItem(
                                1, variant1Id, null, p1.getProductName(), p1.getImage(),
                                "M", "Đen", null, p1.getPrice(), 1, 1));
                        CheckoutRequest req = new CheckoutRequest();
                        req.setReceiverName("Race Stock Buyer");
                        req.setReceiverPhone("0909111222");
                        req.setShippingAddress("120 Nguyễn Huệ, TP. Huế");
                        req.setPaymentMethod("COD");
                        Order order = orderService.placeOrder(thuyen.getUserId(), cart, req);
                        createdOrderIds.add(order.getOrderId());
                        stockWinners.incrementAndGet();
                    } catch (OutOfStockException expected) {
                        outOfStockLosers.incrementAndGet();
                    } catch (Throwable t) {
                        unexpectedErrors1.add(t);
                    }
                });
            }

            assertTrue(ready1.await(10, TimeUnit.SECONDS));
            start1.countDown();
            pool1.shutdown();
            assertTrue(pool1.awaitTermination(20, TimeUnit.SECONDS));
            assertTrue(unexpectedErrors1.isEmpty(), () -> "Unexpected errors: " + unexpectedErrors1);
            assertEquals(1, stockWinners.get());
            assertEquals(threads - 1, outOfStockLosers.get());
            assertEquals(0, jdbcTemplate.queryForObject(
                    "SELECT stock FROM dbo.ProductVariants WHERE variantId = ?", Integer.class, variant1Id));

            // Part 2: 5 concurrent threads racing for a voucher with usageLimit = 1
            jdbcTemplate.update(
                    "INSERT INTO dbo.Vouchers (code, discountType, discountValue, maxDiscount, minOrderAmount, usageLimit, usedCount, active) "
                            + "VALUES (?, 'FIXED', 50000, NULL, 0, 1, 0, 1)",
                    raceVoucherCode);
            raceVoucherId = jdbcTemplate.queryForObject(
                    "SELECT voucherId FROM dbo.Vouchers WHERE code = ?", Integer.class, raceVoucherCode);

            ExecutorService pool2 = Executors.newFixedThreadPool(threads);
            CountDownLatch ready2 = new CountDownLatch(threads);
            CountDownLatch start2 = new CountDownLatch(1);
            AtomicInteger voucherWinners = new AtomicInteger();
            AtomicInteger voucherLosers = new AtomicInteger();
            List<Throwable> unexpectedErrors2 = Collections.synchronizedList(new ArrayList<>());

            for (int i = 0; i < threads; i++) {
                pool2.submit(() -> {
                    ready2.countDown();
                    try {
                        start2.await();
                        ShoppingCart cart = new ShoppingCart();
                        cart.getItems().add(new CartItem(
                                2, variant2Id, null, p2.getProductName(), p2.getImage(),
                                "L", "Xám", null, p2.getPrice(), 1, variant2StockBefore));
                        CheckoutRequest req = new CheckoutRequest();
                        req.setReceiverName("Race Voucher Buyer");
                        req.setReceiverPhone("0909111222");
                        req.setShippingAddress("120 Nguyễn Huệ, TP. Huế");
                        req.setPaymentMethod("COD");
                        req.setVoucherCode(raceVoucherCode);
                        Order order = orderService.placeOrder(thuyen.getUserId(), cart, req);
                        createdOrderIds.add(order.getOrderId());
                        voucherWinners.incrementAndGet();
                    } catch (OrderService.OrderBusinessException expected) {
                        voucherLosers.incrementAndGet();
                    } catch (Throwable t) {
                        unexpectedErrors2.add(t);
                    }
                });
            }

            assertTrue(ready2.await(10, TimeUnit.SECONDS));
            start2.countDown();
            pool2.shutdown();
            assertTrue(pool2.awaitTermination(20, TimeUnit.SECONDS));
            assertTrue(unexpectedErrors2.isEmpty(), () -> "Unexpected errors: " + unexpectedErrors2);
            assertEquals(1, voucherWinners.get());
            assertEquals(threads - 1, voucherLosers.get());
            assertEquals(1, jdbcTemplate.queryForObject(
                    "SELECT usedCount FROM dbo.Vouchers WHERE voucherId = ?", Integer.class, raceVoucherId));
            assertEquals(variant2StockBefore - 1, jdbcTemplate.queryForObject(
                    "SELECT stock FROM dbo.ProductVariants WHERE variantId = ?", Integer.class, variant2Id));
        } finally {
            for (Integer orderId : createdOrderIds) {
                jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE linkUrl = ?", "/orders/" + orderId);
                jdbcTemplate.update("DELETE FROM dbo.OrderDetails WHERE orderId = ?", orderId);
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", orderId);
            }
            if (raceVoucherId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Vouchers WHERE voucherId = ?", raceVoucherId);
            }
            if (variant1StockBefore != null) {
                jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE variantId = ?", variant1StockBefore, variant1Id);
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stock1Before);
            if (variant2StockBefore != null) {
                jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE variantId = ?", variant2StockBefore, variant2Id);
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 2", stock2Before);
        }
    }

    @Test
    void calculateShippingSummaryShouldRespectExactFreeshipBoundaries() {
        var negative = orderService.calculateShippingSummary(-100L);
        assertEquals(0L, negative.shippingFee());
        assertEquals(500_000L, negative.freeshipThreshold());
        assertEquals(500_000L, negative.remainingForFreeship());
        assertEquals(0, negative.freeshipPercent());

        var zero = orderService.calculateShippingSummary(0L);
        assertEquals(0L, zero.shippingFee());
        assertEquals(500_000L, zero.remainingForFreeship());
        assertEquals(0, zero.freeshipPercent());

        var half = orderService.calculateShippingSummary(250_000L);
        assertEquals(30_000L, half.shippingFee());
        assertEquals(250_000L, half.remainingForFreeship());
        assertEquals(50, half.freeshipPercent());

        var justBelow = orderService.calculateShippingSummary(499_999L);
        assertEquals(30_000L, justBelow.shippingFee());
        assertEquals(1L, justBelow.remainingForFreeship());
        assertEquals(100, justBelow.freeshipPercent());

        var exact = orderService.calculateShippingSummary(500_000L);
        assertEquals(0L, exact.shippingFee());
        assertEquals(0L, exact.remainingForFreeship());
        assertEquals(100, exact.freeshipPercent());
    }
}
