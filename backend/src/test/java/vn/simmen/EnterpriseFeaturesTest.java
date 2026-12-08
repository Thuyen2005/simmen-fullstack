package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.RequestDispatcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.dto.CheckoutRequest;
import vn.simmen.entity.Order;
import vn.simmen.entity.Product;
import vn.simmen.entity.User;
import vn.simmen.entity.Voucher;
import vn.simmen.model.CartItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.repository.VoucherRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.OutOfStockException;

@SpringBootTest
class EnterpriseFeaturesTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VoucherRepository voucherRepository;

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
    void dynamicShippingAndVoucherEngineShouldCalculateAndRollbackCleanly() throws Exception {
        mockMvc.perform(get("/api/vouchers/validate").param("code", "SIMMEN50K").param("subtotal", "798000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.discountAmount").value(50000))
                .andExpect(jsonPath("$.shippingFee").value(0))
                .andExpect(jsonPath("$.finalTotal").value(748000));

        mockMvc.perform(get("/api/vouchers/validate").param("code", "SIMMEN50K").param("subtotal", "399000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.shippingFee").value(30000));

        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        Product p1 = productRepository.findById(1).orElseThrow();
        int stock1Before = p1.getStock();
        Voucher simmen50kBefore = voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow();
        int usedBefore = simmen50kBefore.getUsedCount();

        Integer underOrderId = null;
        Integer voucherOrderId = null;
        try {
            // Order under 500k -> 30.000đ shipping fee
            ShoppingCart smallCart = new ShoppingCart();
            smallCart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "M", p1.getPrice(), 1, p1.getStock()));
            CheckoutRequest smallReq = new CheckoutRequest();
            smallReq.setReceiverName("Under 500k Test");
            smallReq.setReceiverPhone("0901234567");
            smallReq.setShippingAddress("TP. Huế");

            Order smallOrder = orderService.placeOrder(thuyen.getUserId(), smallCart, smallReq);
            underOrderId = smallOrder.getOrderId();
            assertEquals(30000L, smallOrder.getShippingFee());
            assertEquals(429000L, smallOrder.getTotalAmount());

            // Order >= 500k with SIMMEN50K -> 0đ shipping, 50.000đ discount, usedCount + 1
            ShoppingCart voucherCart = new ShoppingCart();
            voucherCart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "L", p1.getPrice(), 2, p1.getStock()));
            CheckoutRequest voucherReq = new CheckoutRequest();
            voucherReq.setReceiverName("Voucher Test");
            voucherReq.setReceiverPhone("0901234567");
            voucherReq.setShippingAddress("TP. Huế");
            voucherReq.setVoucherCode("SIMMEN50K");

            Order voucherOrder = orderService.placeOrder(thuyen.getUserId(), voucherCart, voucherReq);
            voucherOrderId = voucherOrder.getOrderId();
            assertEquals(0L, voucherOrder.getShippingFee());
            assertEquals(50000L, voucherOrder.getDiscountAmount());
            assertEquals("SIMMEN50K", voucherOrder.getVoucherCode());
            assertEquals(748000L, voucherOrder.getTotalAmount());
            assertEquals(usedBefore + 1, voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow().getUsedCount());

            // Rollback test: oversell with voucher must keep stock and usedCount unchanged
            ShoppingCart failCart = new ShoppingCart();
            failCart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "M", p1.getPrice(), 999999, p1.getStock()));
            assertThrows(OutOfStockException.class, () -> orderService.placeOrder(thuyen.getUserId(), failCart, voucherReq));
            assertEquals(usedBefore + 1, voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow().getUsedCount());
        } finally {
            if (underOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", underOrderId);
                jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = stock + 1 WHERE productId = 1 AND size = 'M'");
            }
            if (voucherOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", voucherOrderId);
                jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = stock + 2 WHERE productId = 1 AND size = 'L'");
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stock1Before);
            jdbcTemplate.update("UPDATE dbo.Vouchers SET usedCount = ? WHERE code = 'SIMMEN50K'", usedBefore);
        }
    }

    @Test
    void wishlistAndReviewsShouldPersistAndEscapeXssSafely() throws Exception {
        MockHttpSession session = loginAs("thuyen", "123");
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();

        try {
            // Toggle wishlist ON
            mockMvc.perform(post("/api/wishlist/toggle/1").session(session).with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.inWishlist").value(true));

            mockMvc.perform(get("/wishlist").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Áo Polo SIMMEN Pique Đen Cổ Điển")));

            // Toggle wishlist OFF
            mockMvc.perform(post("/api/wishlist/toggle/1").session(session).with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.inWishlist").value(false));

            // Submit review with XSS payload -> escaped cleanly
            mockMvc.perform(post("/product-detail/1/reviews").session(session).with(csrf())
                    .param("rating", "5")
                    .param("comment", "<script>alert('xss')</script> Vải rất đẹp!"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/product-detail/1?msg=review_added#reviews-tab-anchor"));

            Integer latestReviewId = jdbcTemplate.queryForObject(
                    "SELECT TOP 1 reviewId FROM dbo.ProductReviews WHERE userId = ? AND productId = 1 ORDER BY reviewId DESC",
                    Integer.class, thuyen.getUserId());
            assertNotNull(latestReviewId);

            mockMvc.perform(get("/product-detail/1"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("<script>alert('xss')</script>"))))
                    .andExpect(content().string(containsString("&lt;script&gt;")));
        } finally {
            jdbcTemplate.update("DELETE FROM dbo.Wishlists WHERE userId = ? AND productId = 1", thuyen.getUserId());
            jdbcTemplate.update("DELETE FROM dbo.ProductReviews WHERE userId = ? AND comment LIKE ?", thuyen.getUserId(), "%alert('xss')%");
        }
    }

    @Test
    void errorPagesReviewBoundsAndGalleryCrudShouldHold() throws Exception {
        MockHttpSession custSession = loginAs("thuyen", "123");

        // 1. Error pages: 403 / 404 / 500 views & API 404 JSON
        mockMvc.perform(get("/does-not-exist-r52").session(custSession))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("404")));

        mockMvc.perform(get("/api/does-not-exist-r52").session(custSession).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        mockMvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 403))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("403")));

        mockMvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(containsString("500")));

        // 2. Review bounds: rating 0, rating 6, blank comment, >500 chars
        int reviewsBefore = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.ProductReviews WHERE productId = 1", Integer.class);
        String over500 = "x".repeat(501);

        for (String[] badReview : new String[][] {
                { "0", "Rating below 1" },
                { "6", "Rating above 5" },
                { "5", "   " },
                { "5", over500 }
        }) {
            mockMvc.perform(post("/product-detail/1/reviews").session(custSession).with(csrf())
                    .param("rating", badReview[0])
                    .param("comment", badReview[1]))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/product-detail/1?error=review_invalid#reviews-tab-anchor"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash().attributeExists("reviewErrorMessage"));
        }
        assertEquals(reviewsBefore, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.ProductReviews WHERE productId = 1", Integer.class));

        // 3. Gallery CRUD (add -> set primary -> restore primary -> delete)
        MockHttpSession adminSession = loginAs("admin", "123");
        byte[] validPng = new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        };
        Integer originalPrimaryId = jdbcTemplate.queryForObject(
                "SELECT TOP 1 imageId FROM dbo.ProductImages WHERE productId = 1 AND isPrimary = 1",
                Integer.class);
        Integer createdImageId = null;
        try {
            MockMultipartFile pngFile = new MockMultipartFile(
                    "imageFile", "r52-gallery.png", "image/png", validPng);
            mockMvc.perform(multipart("/admin/products/1/images/add")
                    .file(pngFile)
                    .param("altText", "R5.2 Gallery Test")
                    .param("setPrimary", "false")
                    .session(adminSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products/1/edit?msg=image_added#gallery-section"));

            createdImageId = jdbcTemplate.queryForObject(
                    "SELECT TOP 1 imageId FROM dbo.ProductImages WHERE productId = 1 AND altText = 'R5.2 Gallery Test' ORDER BY imageId DESC",
                    Integer.class);
            assertNotNull(createdImageId);

            mockMvc.perform(post("/admin/products/1/images/" + createdImageId + "/primary")
                    .session(adminSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products/1/edit?msg=image_primary#gallery-section"));

            if (originalPrimaryId != null) {
                mockMvc.perform(post("/admin/products/1/images/" + originalPrimaryId + "/primary")
                        .session(adminSession).with(csrf()))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(redirectedUrl("/admin/products/1/edit?msg=image_primary#gallery-section"));
            }

            mockMvc.perform(post("/admin/products/1/images/" + createdImageId + "/delete")
                    .session(adminSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products/1/edit?msg=image_deleted#gallery-section"));
            assertEquals(0, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM dbo.ProductImages WHERE imageId = ?", Integer.class, createdImageId));
            createdImageId = null;
        } finally {
            if (createdImageId != null) {
                jdbcTemplate.update("DELETE FROM dbo.ProductImages WHERE imageId = ?", createdImageId);
            }
        }
    }

    @Test
    void paginationForOrdersNotificationsWishlistAndProductReviewsShouldWorkAccurately() throws Exception {
        MockHttpSession custSession = loginAs("thuyen", "123");
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();

        mockMvc.perform(get("/orders").param("page", "1").session(custSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("orderPage", "currentPage", "totalPages"));

        mockMvc.perform(get("/orders").param("page", "99").session(custSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("orderPage"));

        mockMvc.perform(get("/notifications").param("page", "1").session(custSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("notificationPage", "currentPage", "totalPages"));

        mockMvc.perform(get("/wishlist").param("page", "1").session(custSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("wishlistPage", "currentPage", "totalPages"));

        int beforeCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.ProductReviews WHERE productId = 1", Integer.class);
        try {
            for (int i = 1; i <= 7; i++) {
                jdbcTemplate.update(
                        "INSERT INTO dbo.ProductReviews (productId, userId, rating, comment, createdAt) VALUES (?, ?, ?, ?, DATEADD(MINUTE, ?, GETDATE()))",
                        1, thuyen.getUserId(), (i % 5) + 1, "R2-4.1 Paged Review " + i, -i);
            }
            mockMvc.perform(get("/product-detail/1").param("reviewPage", "2"))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("reviewCurrentPage", 2))
                    .andExpect(model().attribute("activeReviewsTab", true))
                    .andExpect(content().string(containsString("Phân trang đánh giá")));

            var paged = context.getBean(vn.simmen.service.ReviewService.class).getProductReviews(1, 2, 6);
            assertEquals(beforeCount + 7, paged.totalReviews());
            assertEquals(2, paged.currentPage());
            assertEquals((beforeCount + 7 + 5) / 6, paged.totalPages());
        } finally {
            jdbcTemplate.update("DELETE FROM dbo.ProductReviews WHERE productId = 1 AND comment LIKE 'R2-4.1 Paged Review %'");
        }
    }
}
