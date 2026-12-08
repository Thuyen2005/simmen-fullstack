package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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

import vn.simmen.dto.CheckoutRequest;
import vn.simmen.entity.Notification;
import vn.simmen.entity.Order;
import vn.simmen.entity.Product;
import vn.simmen.entity.User;
import vn.simmen.entity.Voucher;
import vn.simmen.model.CartItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.repository.NotificationRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.service.LoyaltyService;
import vn.simmen.service.NotificationService;
import vn.simmen.service.OrderService;

@SpringBootTest
class AccountHubAndLoyaltyTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private LoyaltyService loyaltyService;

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
    void voucherVaultAndCheckoutPrefillShouldWork() throws Exception {
        Integer flywayV3 = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.flyway_schema_history WHERE version = '3' AND success = 1",
                Integer.class);
        assertEquals(1, flywayV3);

        mockMvc.perform(get("/vouchers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kho Voucher SIMMEN")))
                .andExpect(content().string(containsString("SIMMEN50K")))
                .andExpect(content().string(containsString("VIP10")));

        MockHttpSession session = loginAs("thuyen", "123");
        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                .param("productId", "1")
                .param("size", "M")
                .param("quantity", "2"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/checkout").session(session).param("voucher", "SIMMEN50K"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SIMMEN50K")));
    }

    @Test
    void notificationsShouldEnforceOwnershipAndReadAll() throws Exception {
        mockMvc.perform(get("/notifications"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(post("/api/notifications/read-all").with(csrf()))
                .andExpect(status().isUnauthorized());

        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        Product p1 = productRepository.findById(1).orElseThrow();
        int stockBefore = p1.getStock();
        int mStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'", Integer.class);
        Integer createdOrderId = null;

        try {
            ShoppingCart cart = new ShoppingCart();
            cart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "M", p1.getPrice(), 1, p1.getStock()));
            CheckoutRequest req = new CheckoutRequest();
            req.setReceiverName("Notif Guard Test");
            req.setReceiverPhone("0901234567");
            req.setShippingAddress("TP. Huế");

            Order order = orderService.placeOrder(thuyen.getUserId(), cart, req);
            createdOrderId = order.getOrderId();

            List<Notification> thuyenUnread = notificationService
                    .getUserNotifications(thuyen.getUserId(), true, 1, 30)
                    .getContent();
            assertFalse(thuyenUnread.isEmpty());
            Integer targetNotifId = thuyenUnread.get(0).getNotificationId();

            // Another user attempting to mark thuyen's notification read must NOT succeed
            MockHttpSession otherSession = loginAs("minhquan", "123");
            mockMvc.perform(post("/notifications/" + targetNotifId + "/read").session(otherSession).with(csrf()))
                    .andExpect(status().is3xxRedirection());
            assertFalse(notificationRepository.findById(targetNotifId).orElseThrow().getIsRead());

            // Owner marks all read via API
            MockHttpSession ownerSession = loginAs("thuyen", "123");
            mockMvc.perform(get("/notifications").session(ownerSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Đặt hàng thành công #" + createdOrderId)));

            mockMvc.perform(post("/api/notifications/read-all").session(ownerSession).with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.unreadCount").value(0));
            assertTrue(notificationRepository.findById(targetNotifId).orElseThrow().getIsRead());
        } finally {
            if (createdOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE userId = ? AND linkUrl = ?",
                        thuyen.getUserId(), "/orders/" + createdOrderId);
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", createdOrderId);
            }
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE productId = 1 AND size = 'M'", mStockBefore);
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stockBefore);
        }
    }

    @Test
    void loyaltyPointsShouldAwardIdempotentlyAndRedeemAtomically() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        int pointsBefore = thuyen.getLoyaltyPoints();
        Product p1 = productRepository.findById(1).orElseThrow();
        int stockBefore = p1.getStock();
        int lStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'L'", Integer.class);
        Integer createdOrderId = null;
        String redeemedCode = null;

        try {
            ShoppingCart cart = new ShoppingCart();
            cart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "L", p1.getPrice(), 2, p1.getStock()));
            CheckoutRequest req = new CheckoutRequest();
            req.setReceiverName("Loyalty Test");
            req.setReceiverPhone("0901234567");
            req.setShippingAddress("TP. Huế");

            Order order = orderService.placeOrder(thuyen.getUserId(), cart, req);
            createdOrderId = order.getOrderId();

            orderService.updateOrderStatusByAdmin(createdOrderId, Order.STATUS_SHIPPING);
            orderService.updateOrderStatusByAdmin(createdOrderId, Order.STATUS_COMPLETED);

            int expectedAward = (int) (order.getTotalAmount() / 1000L);
            int pointsAfterComplete = userRepository.findById(thuyen.getUserId()).orElseThrow().getLoyaltyPoints();
            assertEquals(pointsBefore + expectedAward, pointsAfterComplete);

            // Second award call on same order must be idempotent (0 extra points)
            assertEquals(0, loyaltyService.awardPointsForCompletedOrder(order));
            assertEquals(pointsAfterComplete, userRepository.findById(thuyen.getUserId()).orElseThrow().getLoyaltyPoints());

            // Redeem 500 points via Profile endpoint
            MockHttpSession session = loginAs("thuyen", "123");
            mockMvc.perform(get("/profile").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Trạng thái đơn hàng")))
                    .andExpect(content().string(containsString("SIMMEN Points")));

            mockMvc.perform(post("/profile/loyalty/redeem").session(session).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/profile"));

            int pointsAfterRedeem = userRepository.findById(thuyen.getUserId()).orElseThrow().getLoyaltyPoints();
            assertEquals(pointsAfterComplete - LoyaltyService.POINTS_TO_REDEEM_VOUCHER, pointsAfterRedeem);

            redeemedCode = jdbcTemplate.queryForObject(
                    "SELECT TOP 1 code FROM dbo.Vouchers WHERE code LIKE 'SMPT-%' ORDER BY voucherId DESC",
                    String.class);
            assertNotNull(redeemedCode);

            mockMvc.perform(get("/orders").param("status", "2").session(session))
                    .andExpect(status().isOk());
        } finally {
            if (redeemedCode != null) {
                jdbcTemplate.update("DELETE FROM dbo.Vouchers WHERE code = ?", redeemedCode);
            }
            if (createdOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.LoyaltyTransactions WHERE orderId = ?", createdOrderId);
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", createdOrderId);
            }
            jdbcTemplate.update("DELETE FROM dbo.LoyaltyTransactions WHERE userId = ? AND orderId IS NULL", thuyen.getUserId());
            jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE userId = ? AND (linkUrl LIKE '/orders/%' OR linkUrl = '/profile' OR linkUrl LIKE '/checkout%')", thuyen.getUserId());
            jdbcTemplate.update("UPDATE dbo.Users SET loyaltyPoints = ? WHERE userId = ?", pointsBefore, thuyen.getUserId());
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE productId = 1 AND size = 'L'", lStockBefore);
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stockBefore);
        }
    }

    @Test
    void profileValidationErrorShouldPreserveFullLoyaltyAndOrderCountsModel() throws Exception {
        MockHttpSession session = loginAs("thuyen", "123");

        mockMvc.perform(post("/profile/info").session(session).with(csrf())
                        .param("fullName", "")
                        .param("email", "invalid-email"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("profileUser", "orderCounts", "loyaltyHistory", "redeemCost"))
                .andExpect(content().string(containsString("Trạng thái đơn hàng")));

        mockMvc.perform(post("/profile/password").session(session).with(csrf())
                        .param("oldPassword", "123")
                        .param("newPassword", "1")
                        .param("confirmPassword", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("profileUser", "orderCounts", "loyaltyHistory", "redeemCost"))
                .andExpect(content().string(containsString("SIMMEN Points")));
    }

    @Test
    void wishlistRemoveAndSingleNotificationMarkReadAndUnreadTabShouldWork() throws Exception {
        MockHttpSession custSession = loginAs("thuyen", "123");
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();

        try {
            jdbcTemplate.update("DELETE FROM dbo.Wishlists WHERE userId = ? AND productId = 2", thuyen.getUserId());

            // 1. Add product #2 to wishlist -> verify /product-detail/2 reflects state & /wishlist renders it -> POST /wishlist/remove deletes it
            mockMvc.perform(get("/product-detail/2").session(custSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("data-wishlist-toggle=\"2\"")))
                    .andExpect(content().string(containsString("Yêu thích")));

            mockMvc.perform(post("/api/wishlist/toggle/2").session(custSession).with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.inWishlist").value(true));

            mockMvc.perform(get("/product-detail/2").session(custSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("is-active")))
                    .andExpect(content().string(containsString("aria-pressed=\"true\"")))
                    .andExpect(content().string(containsString("Đã thích")));

            mockMvc.perform(get("/wishlist").session(custSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("/product-detail/2")));

            mockMvc.perform(post("/wishlist/remove").session(custSession).with(csrf())
                            .param("productId", "2"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/wishlist?msg=removed"));

            assertEquals(0, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM dbo.Wishlists WHERE userId = ? AND productId = 2",
                    Integer.class, thuyen.getUserId()));

            // 2. Insert unread notification -> verify ?tab=unread shows it -> owner POST /notifications/{id}/read marks read
            jdbcTemplate.update(
                    "INSERT INTO dbo.Notifications (userId, title, message, type, linkUrl, isRead, createdAt) VALUES (?, ?, ?, ?, ?, 0, GETDATE())",
                    thuyen.getUserId(), "R2-5.1 Unread Title", "R2-5.1 Unread Body", "ORDER", "/orders");
            Integer notifId = jdbcTemplate.queryForObject(
                    "SELECT TOP 1 notificationId FROM dbo.Notifications WHERE userId = ? AND title = 'R2-5.1 Unread Title' ORDER BY notificationId DESC",
                    Integer.class, thuyen.getUserId());
            assertNotNull(notifId);

            mockMvc.perform(get("/notifications").param("tab", "unread").session(custSession))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("unreadOnly", true))
                    .andExpect(content().string(containsString("R2-5.1 Unread Title")));

            mockMvc.perform(post("/notifications/" + notifId + "/read").session(custSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/notifications?msg=marked_read"));

            assertTrue(notificationRepository.findById(notifId).orElseThrow().getIsRead());
        } finally {
            jdbcTemplate.update("DELETE FROM dbo.Wishlists WHERE userId = ? AND productId = 2", thuyen.getUserId());
            jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE userId = ? AND title = 'R2-5.1 Unread Title'", thuyen.getUserId());
        }
    }

    @Test
    void profileNameUpdateShouldSyncNavbarWithoutDbLookupAndOrderCountsShouldAggregate() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        String originalFullName = thuyen.getFullName();
        MockHttpSession session = loginAs("thuyen", "123");

        try {
            mockMvc.perform(post("/profile/info").session(session).with(csrf())
                            .param("fullName", "Thuyên VIP QA")
                            .param("email", thuyen.getEmail())
                            .param("phone", thuyen.getPhone() != null ? thuyen.getPhone() : "0901234567")
                            .param("address", thuyen.getAddress() != null ? thuyen.getAddress() : "TP. Huế"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/profile"));

            mockMvc.perform(get("/home").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Thuyên VIP QA")));

            var counts = orderService.getCustomerOrderStatusCounts(thuyen.getUserId());
            assertTrue(counts.containsKey("pending"));
            assertTrue(counts.containsKey("shipping"));
            assertTrue(counts.containsKey("completed"));
            assertTrue(counts.containsKey("cancelled"));
            assertEquals(4, counts.size());
        } finally {
            jdbcTemplate.update("UPDATE dbo.Users SET fullName = ? WHERE userId = ?", originalFullName, thuyen.getUserId());
        }
    }

    @Test
    void profileShouldRenderLoyaltyHistoryAndCheckoutShouldRenderPublicVouchers() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        MockHttpSession session = loginAs("thuyen", "123");

        jdbcTemplate.update(
                "INSERT INTO dbo.LoyaltyTransactions (userId, orderId, pointsDelta, reason, createdAt) VALUES (?, NULL, ?, ?, GETDATE())",
                thuyen.getUserId(), 125, "R4-4.3 Loyalty History Check");
        try {
            mockMvc.perform(get("/profile").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Lịch sử điểm gần đây")))
                    .andExpect(content().string(containsString("R4-4.3 Loyalty History Check")))
                    .andExpect(content().string(containsString("+125")));

            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                            .param("productId", "1")
                            .param("size", "M")
                            .param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());

            mockMvc.perform(get("/checkout").session(session))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeExists("publicVouchers"))
                    .andExpect(content().string(containsString("data-voucher-chip=\"SIMMEN50K\"")));
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM dbo.LoyaltyTransactions WHERE userId = ? AND reason = 'R4-4.3 Loyalty History Check'",
                    thuyen.getUserId());
        }
    }

    @Test
    void loyaltyRedeemShouldRejectInsufficientPointsAndPreventConcurrentDoubleSpend() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        int originalPoints = thuyen.getLoyaltyPoints();
        List<String> createdCodes = Collections.synchronizedList(new ArrayList<>());

        try {
            // 1. Insufficient points (< 500) -> flash errorLoyalty, points untouched
            jdbcTemplate.update("UPDATE dbo.Users SET loyaltyPoints = 499 WHERE userId = ?", thuyen.getUserId());
            MockHttpSession session = loginAs("thuyen", "123");
            mockMvc.perform(post("/profile/loyalty/redeem").session(session).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/profile"))
                    .andExpect(flash().attribute("errorLoyalty", containsString("500 SIMMEN Points")));
            assertEquals(499, userRepository.findById(thuyen.getUserId()).orElseThrow().getLoyaltyPoints());

            // 2. Concurrent race at exact threshold (500 points, 4 simultaneous calls) -> strictly 1 succeeds
            jdbcTemplate.update("UPDATE dbo.Users SET loyaltyPoints = 500 WHERE userId = ?", thuyen.getUserId());
            int threads = 4;
            ExecutorService pool = Executors.newFixedThreadPool(threads);
            CountDownLatch ready = new CountDownLatch(threads);
            CountDownLatch start = new CountDownLatch(1);
            AtomicInteger successCount = new AtomicInteger(0);
            AtomicInteger rejectedCount = new AtomicInteger(0);
            List<Future<?>> futures = new ArrayList<>();

            try {
                for (int i = 0; i < threads; i++) {
                    futures.add(pool.submit(() -> {
                        ready.countDown();
                        try {
                            start.await(5, TimeUnit.SECONDS);
                            Voucher v = loyaltyService.redeemPointsForVoucher(thuyen.getUserId());
                            createdCodes.add(v.getCode());
                            successCount.incrementAndGet();
                        } catch (IllegalArgumentException ex) {
                            rejectedCount.incrementAndGet();
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                        }
                    }));
                }
                assertTrue(ready.await(5, TimeUnit.SECONDS));
                start.countDown();
                for (Future<?> f : futures) {
                    f.get(15, TimeUnit.SECONDS);
                }
            } finally {
                pool.shutdownNow();
            }

            assertEquals(1, successCount.get(), "Exactly one thread may redeem the 500 points");
            assertEquals(threads - 1, rejectedCount.get());
            assertEquals(0, userRepository.findById(thuyen.getUserId()).orElseThrow().getLoyaltyPoints());
        } finally {
            for (String code : createdCodes) {
                jdbcTemplate.update("DELETE FROM dbo.Vouchers WHERE code = ?", code);
                jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE userId = ? AND linkUrl = ?",
                        thuyen.getUserId(), "/checkout?voucher=" + code);
            }
            jdbcTemplate.update("DELETE FROM dbo.LoyaltyTransactions WHERE userId = ? AND orderId IS NULL", thuyen.getUserId());
            jdbcTemplate.update("UPDATE dbo.Users SET loyaltyPoints = ? WHERE userId = ?", originalPoints, thuyen.getUserId());
        }
    }
}
