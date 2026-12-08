package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import jakarta.persistence.EntityManagerFactory;
import vn.simmen.entity.ProductVariant;
import vn.simmen.model.CartItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.repository.ProductVariantRepository;
import vn.simmen.service.CartService;
import vn.simmen.service.CategoryService;
import vn.simmen.service.NotificationService;
import vn.simmen.service.OrderService;

@SpringBootTest
class CartModuleTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProductVariantRepository variantRepository;

    @Autowired
    private CartService cartService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void cartShouldSeparateItemsBySizeMergeSameSizeAndCapAtStock() throws Exception {
        MockHttpSession session = new MockHttpSession();

        // Add product #1 Size M (qty 1) and Size L (qty 2)
        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                .param("productId", "1")
                .param("size", "M")
                .param("quantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?msg=added"));

        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                .param("productId", "1")
                .param("size", "L")
                .param("quantity", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?msg=added"));

        ShoppingCart cart = (ShoppingCart) session.getAttribute(CartService.CART_SESSION_KEY);
        assertEquals(2, cart.getItems().size());
        assertEquals(3, cart.getTotalItems());
        assertEquals(3 * 399000L, cart.getTotalAmount());

        // Add product #1 Size M (qty 2) -> merges into Size M (qty 3)
        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                .param("productId", "1")
                .param("size", "M")
                .param("quantity", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?msg=added"));

        assertEquals(2, cart.getItems().size());
        assertEquals(5, cart.getTotalItems());

        // Update Size M exceeding variant SKU stock -> capped to variant stock
        ProductVariant variantM = variantRepository
                .findFirstByProduct_ProductIdAndSizeIgnoreCaseAndActiveTrueOrderByVariantIdAsc(1, "M")
                .orElseThrow();
        mockMvc.perform(post("/cart/update").session(session).with(csrf())
                .param("key", "1_M")
                .param("quantity", "999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?warn=stock_capped"));

        assertEquals(variantM.getStock(), cart.getItems().get(0).getQuantity());

        // Invalid quantity string edge case
        mockMvc.perform(post("/cart/update").session(session).with(csrf())
                .param("key", "1_M")
                .param("quantity", "abc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?warn=invalid_qty"));

        // Quantity 0 removes line
        mockMvc.perform(post("/cart/update").session(session).with(csrf())
                .param("key", "1_M")
                .param("quantity", "0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?msg=removed"));

        // buyNow=1 exceeding stock must retain ?warn=stock_capped on /checkout
        MockHttpSession buyerSession = new MockHttpSession();
        mockMvc.perform(post("/login").session(buyerSession).with(csrf())
                .param("username", "thuyen")
                .param("password", "123"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/cart/add").session(buyerSession).with(csrf())
                .param("productId", "1")
                .param("size", "M")
                .param("quantity", "999")
                .param("buyNow", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/checkout?warn=stock_capped"));
        mockMvc.perform(get("/checkout").param("warn", "stock_capped").session(buyerSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("đã được điều chỉnh về mức tồn kho tối đa")));

        assertEquals(1, cart.getItems().size());
        assertEquals("1_L", cart.getItems().get(0).getKey());

        // View cart page returns 200
        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isOk());

        // Single remove and bulk remove-selected endpoints
        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                        .param("productId", "1").param("size", "M").param("quantity", "1"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                        .param("productId", "1").param("size", "XL").param("quantity", "1"))
                .andExpect(status().is3xxRedirection());
        assertEquals(3, cart.getItems().size());

        mockMvc.perform(post("/cart/remove").session(session).with(csrf())
                        .param("key", "1_L"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?msg=removed"));
        assertEquals(2, cart.getItems().size());

        mockMvc.perform(post("/cart/remove-selected").session(session).with(csrf())
                        .param("selectedKeys", "1_M", "1_XL"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?msg=removed"));
        assertEquals(0, cart.getItems().size());

        // Clear cart
        mockMvc.perform(post("/cart/clear").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?msg=cleared"));

        ShoppingCart cleared = (ShoppingCart) session.getAttribute(CartService.CART_SESSION_KEY);
        assertTrue(cleared == null || cleared.isEmpty());
        assertFalse(cart.getItems().isEmpty() && cleared != null);
    }

    @Test
    void batchQueriesInCategoryCartOrderAndNotificationShouldEliminateNPlusOne() {
        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        Statistics stats = sessionFactory.getStatistics();
        boolean previousEnabled = stats.isStatisticsEnabled();
        stats.setStatisticsEnabled(true);

        try {
            // 1. Category counts -> 1 GROUP BY query regardless of number of categories
            stats.clear();
            Map<Integer, Long> catCounts = categoryService.getProductCountsByCategory();
            assertTrue(catCounts.size() >= 6);
            assertTrue(stats.getPrepareStatementCount() <= 1,
                    "Expected <= 1 SQL statement for category counts, got " + stats.getPrepareStatementCount());

            // 2. Cart sync with 4 distinct products -> 2 batch queries total
            MockHttpSession session = new MockHttpSession();
            for (int pid = 1; pid <= 4; pid++) {
                cartService.addItem(session, pid, "M", 1);
            }
            stats.clear();
            ShoppingCart synced = cartService.syncCartWithDatabase(session);
            assertEquals(4, synced.getItems().size());
            assertTrue(stats.getPrepareStatementCount() <= 2,
                    "Expected <= 2 SQL statements for 4-item cart sync, got " + stats.getPrepareStatementCount());

            // 3. Order detail -> 2 queries (header + View_OrderDetails)
            stats.clear();
            OrderService.OrderDetailData detail = orderService.getCustomerOrderDetail(5, 2);
            assertEquals(5, detail.order().getOrderId());
            assertFalse(detail.items().isEmpty());
            assertTrue(stats.getPrepareStatementCount() <= 2,
                    "Expected <= 2 SQL statements for order detail, got " + stats.getPrepareStatementCount());

            // 4. Notification insert via getReferenceById -> 1 INSERT, no SELECT Users
            stats.clear();
            notificationService.createNotification(2, "N+1 Test Title", "Body", "SYSTEM", "/nplus1-test");
            assertEquals(1, stats.getPrepareStatementCount());

            // 5. R2.3: Customer order list + sumQuantities uses <= 2 queries and Admin CSV order export uses 1 query
            stats.clear();
            var userOrders = orderService.getOrdersByUserAndStatus(2, null, 1, 20).getContent();
            Map<Integer, Integer> orderQtys = orderService.getOrderQuantities(userOrders);
            assertFalse(userOrders.isEmpty());
            assertTrue(orderQtys.values().stream().anyMatch(q -> q > 0));
            assertTrue(stats.getPrepareStatementCount() <= 3,
                    "Expected <= 3 SQL statements for customer orders + sumQuantities, got " + stats.getPrepareStatementCount());

            stats.clear();
            var csvOrders = orderService.getOrdersForCsvExport(null, 5000);
            assertFalse(csvOrders.isEmpty());
            assertEquals(1, stats.getPrepareStatementCount());
        } finally {
            jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE linkUrl = '/nplus1-test'");
            stats.setStatisticsEnabled(previousEnabled);
        }
    }

    @Test
    void cartSyncShouldSurfaceClearNoticesWhenAdjustingOrRemovingStaleItems() throws Exception {
        MockHttpSession session = new MockHttpSession();
        cartService.addItem(session, 1, "M", 1);
        ShoppingCart cart = (ShoppingCart) session.getAttribute(CartService.CART_SESSION_KEY);
        cart.getItems().get(0).setQuantity(999);
        cart.getItems().add(new CartItem(999999, null, null, "Sản phẩm Đã Ngừng Bán",
                "images_simmen/sp01.jpg", "M", null, "999999_M", 100_000L, 1, 10));

        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("cartSyncNotices"))
                .andExpect(content().string(containsString("Giỏ hàng vừa được cập nhật")))
                .andExpect(content().string(containsString("Sản phẩm Đã Ngừng Bán")))
                .andExpect(content().string(containsString("điều chỉnh từ 999")));

        assertEquals(1, cart.getItems().size());

        // Notices are consumed once on view so subsequent loads do not stay stuck
        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Giỏ hàng vừa được cập nhật"))));
    }

    @Test
    void cartSyncShouldRefreshStalePricesAndRemoveInactiveProductsOnCheckout() throws Exception {
        Long dbPrice = jdbcTemplate.queryForObject("SELECT price FROM dbo.Products WHERE productId = 1", Long.class);
        MockHttpSession session = new MockHttpSession();
        cartService.addItem(session, 1, "M", 1);
        ShoppingCart cart = (ShoppingCart) session.getAttribute(CartService.CART_SESSION_KEY);
        cart.getItems().get(0).setPrice(10_000L);

        ShoppingCart synced = cartService.syncCartWithDatabase(session);
        assertEquals(1, synced.getItems().size());
        assertEquals(dbPrice, synced.getItems().get(0).getPrice());

        try {
            jdbcTemplate.update("UPDATE dbo.Products SET active = 0 WHERE productId = 1");
            mockMvc.perform(get("/cart").session(session))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeExists("cartSyncNotices"))
                    .andExpect(content().string(containsString("ngừng kinh doanh")));
            assertTrue(cart.isEmpty());
        } finally {
            jdbcTemplate.update("UPDATE dbo.Products SET active = 1 WHERE productId = 1");
        }
    }

    @Test
    void cartAddAndUpdateShouldPreventIntegerOverflowWrapAround() {
        MockHttpSession session = new MockHttpSession();
        CartService.CartResult added = cartService.addItem(session, 1, "XL", 1);
        assertEquals(CartService.CartResult.ADDED, added);

        CartService.CartResult overflow = cartService.addItem(session, 1, "XL", Integer.MAX_VALUE);
        assertEquals(CartService.CartResult.CAPPED_TO_STOCK, overflow);

        ShoppingCart cart = cartService.syncCartWithDatabase(session);
        assertEquals(1, cart.getItems().size());
        int qty = cart.getItems().get(0).getQuantity();
        assertTrue(qty > 0 && qty <= CartService.MAX_ITEM_QUANTITY);
    }

    @Test
    void cartControllerShouldRedirectOnInvalidQtyAndOutOfStockInputs() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                        .param("productId", "abc")
                        .param("quantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?warn=invalid_qty"));

        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                        .param("productId", "1")
                        .param("quantity", "-2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?warn=invalid_qty"));

        mockMvc.perform(post("/cart/add").session(session).with(csrf())
                        .param("productId", "999999")
                        .param("quantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart?warn=out_of_stock"));

        cartService.addItem(session, 1, "M", 1);
        try {
            jdbcTemplate.update("UPDATE dbo.Products SET active = 0 WHERE productId = 1");
            mockMvc.perform(post("/cart/update").session(session).with(csrf())
                            .param("key", "1_M")
                            .param("quantity", "2"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/cart?warn=out_of_stock"));
        } finally {
            jdbcTemplate.update("UPDATE dbo.Products SET active = 1 WHERE productId = 1");
        }
    }
}
