package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.entity.User;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.CartService;

@SpringBootTest
class V1CommerceAndAccountApiTest {

    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("\"orderId\"\\s*:\\s*(\\d+)");
    private static final Pattern ADDRESS_ID_PATTERN = Pattern.compile("\"addressId\"\\s*:\\s*(\\d+)");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CartService cartService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearCounters();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void protectedEndpointsShouldReturn401ForAnonymous() throws Exception {
        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/payments/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/account/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/account/addresses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/account/reviews"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    void codOrderLifecycleTrackingIsolationAndCancelShouldWork() throws Exception {
        User customer = userRepository.findByUsername("thuyen")
                .orElseThrow(() -> new IllegalStateException("Seed user 'thuyen' missing"));
        User admin = userRepository.findByUsername("admin")
                .orElseThrow(() -> new IllegalStateException("Seed user 'admin' missing"));
        SimmenUserDetails customerPrincipal = new SimmenUserDetails(customer);
        SimmenUserDetails adminPrincipal = new SimmenUserDetails(admin);

        Integer productId = jdbcTemplate.queryForObject(
                "SELECT TOP 1 productId FROM dbo.Products WHERE active = 1 AND stock >= 3 ORDER BY productId",
                Integer.class);
        assertNotNull(productId);
        Integer initialStock = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.Products WHERE productId = ?",
                Integer.class, productId);
        assertNotNull(initialStock);

        MockHttpSession session = new MockHttpSession();
        CartService.CartResult added = cartService.addItem(session, productId, null, null, 1);
        assertTrue(added == CartService.CartResult.ADDED || added == CartService.CartResult.UPDATED);

        Integer createdOrderId = null;
        try {
            String checkoutJson = """
                    {
                      "receiverName": "Nguyễn Văn Thuyên",
                      "receiverPhone": "0912345678",
                      "shippingAddress": "123 Đồng Khởi, Quận 1, TP. Hồ Chí Minh",
                      "note": "Giao giờ hành chính",
                      "paymentMethod": "COD"
                    }
                    """;

            MvcResult createRes = mockMvc.perform(post("/api/v1/orders")
                            .session(session)
                            .with(user(customerPrincipal))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(checkoutJson))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.orderId").isNumber())
                    .andExpect(jsonPath("$.data.paymentMethod").value("COD"))
                    .andExpect(jsonPath("$.data.cancellable").value(true))
                    .andExpect(jsonPath("$.data.timeline").isArray())
                    .andReturn();

            createdOrderId = extractFirstId(createRes.getResponse().getContentAsString(), ORDER_ID_PATTERN);
            assertNotNull(createdOrderId);

            assertTrue(cartService.getCart(session, false).isEmpty());

            Integer stockAfterOrder = jdbcTemplate.queryForObject(
                    "SELECT stock FROM dbo.Products WHERE productId = ?",
                    Integer.class, productId);
            assertEquals(initialStock - 1, stockAfterOrder);

            // Order list + detail
            mockMvc.perform(get("/api/v1/orders")
                            .with(user(customerPrincipal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.page.items[0].orderId").isNumber())
                    .andExpect(jsonPath("$.data.statusCounts.pending").isNumber());

            mockMvc.perform(get("/api/v1/orders/" + createdOrderId)
                            .with(user(customerPrincipal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.orderId").value(createdOrderId))
                    .andExpect(jsonPath("$.data.items[0].productId").value(productId));

            // Cross-user isolation: admin (non-owner) calling customer order endpoint gets 404
            mockMvc.perform(get("/api/v1/orders/" + createdOrderId)
                            .with(user(adminPrincipal)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("NOT_FOUND"));

            // Public tracking: matching phone -> masked PII; wrong phone -> 404
            mockMvc.perform(get("/api/v1/orders/track")
                            .param("orderId", String.valueOf(createdOrderId))
                            .param("contact", "0912345678"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.orderId").value(createdOrderId))
                    .andExpect(jsonPath("$.data.maskedReceiverPhone").value("091****678"))
                    .andExpect(jsonPath("$.data.maskedShippingAddress", containsString("***")));

            mockMvc.perform(get("/api/v1/orders/track")
                            .param("orderId", String.valueOf(createdOrderId))
                            .param("contact", "0999999999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("NOT_FOUND"));

            // Reorder adds back to cart cleanly
            mockMvc.perform(post("/api/v1/orders/" + createdOrderId + "/reorder")
                            .session(session)
                            .with(user(customerPrincipal))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.addedItems").value(1));

            // Cancel restores stock
            mockMvc.perform(post("/api/v1/orders/" + createdOrderId + "/cancel")
                            .with(user(customerPrincipal))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value(3))
                    .andExpect(jsonPath("$.data.cancellable").value(false));

            Integer stockAfterCancel = jdbcTemplate.queryForObject(
                    "SELECT stock FROM dbo.Products WHERE productId = ?",
                    Integer.class, productId);
            assertEquals(initialStock, stockAfterCancel);
        } finally {
            cleanupSyntheticOrder(createdOrderId);
        }
    }

    @Test
    void vietqrCheckoutAndSandboxConfirmShouldWork() throws Exception {
        User customer = userRepository.findByUsername("thuyen")
                .orElseThrow(() -> new IllegalStateException("Seed user 'thuyen' missing"));
        User admin = userRepository.findByUsername("admin")
                .orElseThrow(() -> new IllegalStateException("Seed user 'admin' missing"));
        SimmenUserDetails customerPrincipal = new SimmenUserDetails(customer);
        SimmenUserDetails adminPrincipal = new SimmenUserDetails(admin);

        Integer productId = jdbcTemplate.queryForObject(
                "SELECT TOP 1 productId FROM dbo.Products WHERE active = 1 AND stock >= 3 ORDER BY productId",
                Integer.class);
        assertNotNull(productId);

        Integer initialProductStock = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.Products WHERE productId = ?",
                Integer.class, productId);
        List<Map<String, Object>> initialVariantStocks = jdbcTemplate.queryForList(
                "SELECT variantId, stock FROM dbo.ProductVariants WHERE productId = ?",
                productId);

        MockHttpSession session = new MockHttpSession();
        cartService.addItem(session, productId, null, null, 1);

        Integer createdOrderId = null;
        try {
            String checkoutJson = """
                    {
                      "receiverName": "Trần Minh Quân",
                      "receiverPhone": "0987654321",
                      "shippingAddress": "55 Lý Tự Trọng, Quận 1, TP. Hồ Chí Minh",
                      "paymentMethod": "VIETQR"
                    }
                    """;

            MvcResult createRes = mockMvc.perform(post("/api/v1/orders")
                            .session(session)
                            .with(user(customerPrincipal))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(checkoutJson))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.paymentMethod").value("VIETQR"))
                    .andExpect(jsonPath("$.data.onlinePending").value(true))
                    .andReturn();

            createdOrderId = extractFirstId(createRes.getResponse().getContentAsString(), ORDER_ID_PATTERN);
            assertNotNull(createdOrderId);

            // Payment info for owner
            mockMvc.perform(get("/api/v1/payments/" + createdOrderId)
                            .with(user(customerPrincipal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.orderId").value(createdOrderId))
                    .andExpect(jsonPath("$.data.provider").value("VIETQR"))
                    .andExpect(jsonPath("$.data.paymentStatus").value("PENDING"))
                    .andExpect(jsonPath("$.data.vietqrImageUrl", containsString("vietqr.io")))
                    .andExpect(jsonPath("$.data.sandboxConfirmEnabled").value(true));

            // Cross-user access denied (404)
            mockMvc.perform(get("/api/v1/payments/" + createdOrderId)
                            .with(user(adminPrincipal)))
                    .andExpect(status().isNotFound());

            // Sandbox confirm transitions to PAID
            mockMvc.perform(post("/api/v1/payments/" + createdOrderId + "/sandbox-confirm")
                            .with(user(customerPrincipal))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                    .andExpect(jsonPath("$.data.txStatus").value("PAID"));
        } finally {
            cleanupSyntheticOrder(createdOrderId);
            for (Map<String, Object> row : initialVariantStocks) {
                jdbcTemplate.update(
                        "UPDATE dbo.ProductVariants SET stock = ? WHERE variantId = ?",
                        row.get("stock"), row.get("variantId"));
            }
            if (initialProductStock != null) {
                jdbcTemplate.update(
                        "UPDATE dbo.Products SET stock = ? WHERE productId = ?",
                        initialProductStock, productId);
            }
        }
    }

    @Test
    void accountProfileAddressesLoyaltyAndNotificationsShouldWork() throws Exception {
        User customer = userRepository.findByUsername("thuyen")
                .orElseThrow(() -> new IllegalStateException("Seed user 'thuyen' missing"));
        SimmenUserDetails principal = new SimmenUserDetails(customer);

        String origFullName = customer.getFullName();
        String origEmail = customer.getEmail();
        String origPhone = customer.getPhone();
        String origAddress = customer.getAddress();

        Integer addr1Id = null;
        Integer addr2Id = null;

        try {
            // Get & Update profile
            mockMvc.perform(get("/api/v1/account/profile")
                            .with(user(principal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.username").value("thuyen"));

            String updateJson = """
                    {
                      "fullName": "Nguyễn Văn Thuyên Updated",
                      "email": "%s",
                      "phone": "0901234567",
                      "address": "78 Nguyễn Huệ, Quận 1, TP.HCM"
                    }
                    """.formatted(origEmail);

            mockMvc.perform(put("/api/v1/account/profile")
                            .with(user(principal))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(updateJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.fullName").value("Nguyễn Văn Thuyên Updated"));

            // Address book CRUD
            String addr1Json = """
                    {
                      "label": "Văn phòng",
                      "receiverName": "Nguyễn Thuyên",
                      "receiverPhone": "0901234567",
                      "addressLine": "12 Lê Lợi, Quận 1, TP.HCM",
                      "isDefault": true
                    }
                    """;
            MvcResult addr1Res = mockMvc.perform(post("/api/v1/account/addresses")
                            .with(user(principal))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(addr1Json))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.isDefault").value(true))
                    .andReturn();
            addr1Id = extractFirstId(addr1Res.getResponse().getContentAsString(), ADDRESS_ID_PATTERN);

            String addr2Json = """
                    {
                      "label": "Nhà riêng",
                      "receiverName": "Nguyễn Thuyên",
                      "receiverPhone": "0908887777",
                      "addressLine": "45 Hai Bà Trưng, Quận 1, TP.HCM",
                      "isDefault": false
                    }
                    """;
            MvcResult addr2Res = mockMvc.perform(post("/api/v1/account/addresses")
                            .with(user(principal))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(addr2Json))
                    .andExpect(status().isCreated())
                    .andReturn();
            addr2Id = extractFirstId(addr2Res.getResponse().getContentAsString(), ADDRESS_ID_PATTERN);

            mockMvc.perform(patch("/api/v1/account/addresses/" + addr2Id + "/default")
                            .with(user(principal))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.isDefault").value(true));

            mockMvc.perform(get("/api/v1/account/addresses")
                            .with(user(principal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[*].addressId", hasItem(addr2Id)));

            mockMvc.perform(delete("/api/v1/account/addresses/" + addr1Id)
                            .with(user(principal))
                            .with(csrf()))
                    .andExpect(status().isOk());
            addr1Id = null;

            mockMvc.perform(delete("/api/v1/account/addresses/" + addr2Id)
                            .with(user(principal))
                            .with(csrf()))
                    .andExpect(status().isOk());
            addr2Id = null;

            // Loyalty & Notifications
            mockMvc.perform(get("/api/v1/account/loyalty")
                            .with(user(principal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.loyaltyTier", notNullValue()))
                    .andExpect(jsonPath("$.data.pointsToRedeemVoucher").value(500));

            mockMvc.perform(get("/api/v1/account/notifications")
                            .with(user(principal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.unreadCount").isNumber());

            mockMvc.perform(get("/api/v1/account/reviews")
                            .with(user(principal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.reviews").isArray())
                    .andExpect(jsonPath("$.data.pendingProducts").isArray());
        } finally {
            if (addr1Id != null) {
                jdbcTemplate.update("DELETE FROM dbo.UserAddresses WHERE addressId = ?", addr1Id);
            }
            if (addr2Id != null) {
                jdbcTemplate.update("DELETE FROM dbo.UserAddresses WHERE addressId = ?", addr2Id);
            }
            jdbcTemplate.update(
                    "UPDATE dbo.Users SET fullName = ?, email = ?, phone = ?, address = ? WHERE userId = ?",
                    origFullName, origEmail, origPhone != null ? origPhone : "", origAddress != null ? origAddress : "", customer.getUserId());
        }
    }

    private void cleanupSyntheticOrder(Integer orderId) {
        if (orderId == null) {
            return;
        }
        jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE linkUrl = ?", "/orders/" + orderId);
        jdbcTemplate.update("DELETE FROM dbo.PaymentTransactions WHERE orderId = ?", orderId);
        jdbcTemplate.update("DELETE FROM dbo.OrderDetails WHERE orderId = ?", orderId);
        jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", orderId);
    }

    private static Integer extractFirstId(String json, Pattern pattern) {
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return Integer.valueOf(matcher.group(1));
        }
        return null;
    }
}
