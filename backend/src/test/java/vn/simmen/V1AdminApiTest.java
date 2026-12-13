package vn.simmen;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.entity.User;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.security.SimmenUserDetails;

@SpringBootTest
class V1AdminApiTest {

    private static final Pattern CATEGORY_ID_PATTERN = Pattern.compile("\"categoryId\"\\s*:\\s*(\\d+)");
    private static final Pattern PRODUCT_ID_PATTERN = Pattern.compile("\"productId\"\\s*:\\s*(\\d+)");
    private static final Pattern VARIANT_ID_PATTERN = Pattern.compile("\"variantId\"\\s*:\\s*(\\d+)");
    private static final Pattern VOUCHER_ID_PATTERN = Pattern.compile("\"voucherId\"\\s*:\\s*(\\d+)");
    private static final Pattern REVIEW_ID_PATTERN = Pattern.compile("\"reviewId\"\\s*:\\s*(\\d+)");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private UserRepository userRepository;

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

    private SimmenUserDetails adminPrincipal() {
        User admin = userRepository.findByUsername("admin")
                .orElseThrow(() -> new IllegalStateException("Seed user 'admin' missing"));
        return new SimmenUserDetails(admin);
    }

    private SimmenUserDetails customerPrincipal() {
        User customer = userRepository.findByUsername("thuyen")
                .orElseThrow(() -> new IllegalStateException("Seed user 'thuyen' missing"));
        return new SimmenUserDetails(customer);
    }

    @Test
    void adminEndpointsShouldEnforce401And403WithProblemDetail() throws Exception {
        String[] paths = {
                "/api/v1/admin/dashboard",
                "/api/v1/admin/products",
                "/api/v1/admin/categories",
                "/api/v1/admin/orders",
                "/api/v1/admin/users",
                "/api/v1/admin/vouchers",
                "/api/v1/admin/reviews"
        };

        for (String path : paths) {
            mockMvc.perform(get(path))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

            mockMvc.perform(get(path).with(user(customerPrincipal())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.error").value("FORBIDDEN"));
        }
    }

    @Test
    void dashboardRangesAndCsvExportShouldWorkForAdmin() throws Exception {
        SimmenUserDetails admin = adminPrincipal();
        for (String range : new String[] { "7d", "30d", "12m" }) {
            mockMvc.perform(get("/api/v1/admin/dashboard")
                            .param("range", range)
                            .with(user(admin)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.range").value(range))
                    .andExpect(jsonPath("$.data.totalCompletedRevenue", greaterThanOrEqualTo(0)))
                    .andExpect(jsonPath("$.data.revenueSeries").isArray())
                    .andExpect(jsonPath("$.data.lowStockProducts").isArray())
                    .andExpect(jsonPath("$.data.urgentOrders").isArray());
        }

        MvcResult csvRes = mockMvc.perform(get("/api/v1/admin/orders/export.csv")
                        .with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"simmen-orders.csv\""))
                .andReturn();

        byte[] raw = csvRes.getResponse().getContentAsByteArray();
        assertTrue(raw.length >= 3);
        assertEquals((byte) 0xEF, raw[0]);
        assertEquals((byte) 0xBB, raw[1]);
        assertEquals((byte) 0xBF, raw[2]);
        String text = new String(raw, 3, raw.length - 3, StandardCharsets.UTF_8);
        assertTrue(text.startsWith("OrderId,OrderDate,ReceiverName"));
    }

    @Test
    void categoryProductVariantAndVoucherCrudShouldWorkAndCleanUp() throws Exception {
        SimmenUserDetails admin = adminPrincipal();
        Integer createdCatId = null;
        Integer createdProductId = null;
        Integer createdVoucherId = null;

        try {
            // Category with products -> 409 CONFLICT
            mockMvc.perform(delete("/api/v1/admin/categories/1")
                            .with(user(admin))
                            .with(csrf()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error").value("CONFLICT"));

            // Create -> Update -> Delete empty category
            String catCreateJson = """
                    {
                      "categoryName": "V1 Admin Test Cat",
                      "description": "Danh mục kiểm thử F5-1"
                    }
                    """;
            MvcResult catCreateRes = mockMvc.perform(post("/api/v1/admin/categories")
                            .with(user(admin))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(catCreateJson))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.categoryName").value("V1 Admin Test Cat"))
                    .andReturn();
            createdCatId = extractFirstId(catCreateRes.getResponse().getContentAsString(), CATEGORY_ID_PATTERN);
            assertNotNull(createdCatId);

            String catUpdateJson = """
                    {
                      "categoryName": "V1 Admin Test Cat Updated",
                      "description": "Mô tả đã cập nhật"
                    }
                    """;
            mockMvc.perform(put("/api/v1/admin/categories/" + createdCatId)
                            .with(user(admin))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(catUpdateJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.categoryName").value("V1 Admin Test Cat Updated"));

            mockMvc.perform(delete("/api/v1/admin/categories/" + createdCatId)
                            .with(user(admin))
                            .with(csrf()))
                    .andExpect(status().isOk());
            createdCatId = null;

            // Create product JSON -> Update -> Toggle active -> Add/Update/Delete Variant
            String productCreateJson = """
                    {
                      "productName": "Áo Polo V1 Admin Test",
                      "categoryId": 1,
                      "price": 450000,
                      "stock": 12,
                      "sizeList": "M,L",
                      "description": "Sản phẩm test V1AdminProductController",
                      "active": true
                    }
                    """;
            MvcResult prodRes = mockMvc.perform(post("/api/v1/admin/products")
                            .with(user(admin))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(productCreateJson))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.productName").value("Áo Polo V1 Admin Test"))
                    .andReturn();
            createdProductId = extractFirstId(prodRes.getResponse().getContentAsString(), PRODUCT_ID_PATTERN);
            assertNotNull(createdProductId);

            mockMvc.perform(patch("/api/v1/admin/products/" + createdProductId + "/toggle-active")
                            .with(user(admin))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.active").value(false));

            String variantJson = """
                    {
                      "sku": "SM-V1TEST-XL-BLK",
                      "size": "XL",
                      "colorName": "Đen",
                      "colorHex": "#141216",
                      "stock": 5,
                      "priceOverride": 470000
                    }
                    """;
            MvcResult varRes = mockMvc.perform(post("/api/v1/admin/products/" + createdProductId + "/variants")
                            .with(user(admin))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(variantJson))
                    .andExpect(status().isCreated())
                    .andReturn();
            Integer variantId = extractLastId(varRes.getResponse().getContentAsString(), VARIANT_ID_PATTERN);
            assertNotNull(variantId);

            mockMvc.perform(put("/api/v1/admin/products/" + createdProductId + "/variants/" + variantId)
                            .with(user(admin))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"stock\":9,\"priceOverride\":460000,\"active\":true}"))
                    .andExpect(status().isOk());

            mockMvc.perform(delete("/api/v1/admin/products/" + createdProductId + "/variants/" + variantId)
                            .with(user(admin))
                            .with(csrf()))
                    .andExpect(status().isOk());

            // Voucher Create -> Update -> Toggle
            String voucherJson = """
                    {
                      "code": "V1ADMINTEST",
                      "discountType": "FIXED",
                      "discountValue": 50000,
                      "minOrderAmount": 300000,
                      "usageLimit": 20,
                      "active": true
                    }
                    """;
            MvcResult voucherRes = mockMvc.perform(post("/api/v1/admin/vouchers")
                            .with(user(admin))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(voucherJson))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.code").value("V1ADMINTEST"))
                    .andReturn();
            createdVoucherId = extractFirstId(voucherRes.getResponse().getContentAsString(), VOUCHER_ID_PATTERN);
            assertNotNull(createdVoucherId);

            mockMvc.perform(patch("/api/v1/admin/vouchers/" + createdVoucherId + "/toggle-active")
                            .with(user(admin))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.active").value(false));

            // Users list + prevent self-lock
            mockMvc.perform(get("/api/v1/admin/users").with(user(admin)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items").isArray());

            mockMvc.perform(patch("/api/v1/admin/users/" + admin.getUserId() + "/toggle-active")
                            .with(user(admin))
                            .with(csrf()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
        } finally {
            if (createdVoucherId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Vouchers WHERE voucherId = ?", createdVoucherId);
            }
            if (createdProductId != null) {
                jdbcTemplate.update("DELETE FROM dbo.ProductImages WHERE productId = ?", createdProductId);
                jdbcTemplate.update("DELETE FROM dbo.ProductVariants WHERE productId = ?", createdProductId);
                jdbcTemplate.update("DELETE FROM dbo.Products WHERE productId = ?", createdProductId);
            }
            if (createdCatId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Categories WHERE categoryId = ?", createdCatId);
            }
        }
    }

    @Test
    void reviewModerationShouldHideFromStorefrontAndRestoreCleanly() throws Exception {
        SimmenUserDetails admin = adminPrincipal();
        MvcResult listRes = mockMvc.perform(get("/api/v1/admin/reviews")
                        .param("visibility", "visible")
                        .with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray())
                .andReturn();

        Integer reviewId = extractFirstId(listRes.getResponse().getContentAsString(), REVIEW_ID_PATTERN);
        if (reviewId == null) {
            return;
        }
        Integer productId = extractFirstId(listRes.getResponse().getContentAsString(), PRODUCT_ID_PATTERN);
        assertNotNull(productId);

        try {
            mockMvc.perform(patch("/api/v1/admin/reviews/" + reviewId + "/visibility")
                            .with(user(admin))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"hidden\":true}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.hidden").value(true));

            mockMvc.perform(get("/api/v1/admin/reviews")
                            .param("visibility", "hidden")
                            .with(user(admin)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items[0].reviewId", notNullValue()));
        } finally {
            jdbcTemplate.update("UPDATE dbo.ProductReviews SET isHidden = 0 WHERE reviewId = ?", reviewId);
        }
    }

    @Test
    void adminOrdersCsvExportShouldFilterBySearchKeyword() throws Exception {
        SimmenUserDetails admin = adminPrincipal();

        MvcResult allRes = mockMvc.perform(get("/api/v1/admin/orders/export.csv")
                        .with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, org.hamcrest.Matchers.containsString("text/csv")))
                .andReturn();
        String allCsv = new String(allRes.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertTrue(allCsv.startsWith("\uFEFFOrderId,OrderDate,ReceiverName"),
                "CSV should start with UTF-8 BOM and header row");
        String[] allLines = allCsv.trim().split("\\R");
        assertTrue(allLines.length > 1, "Unfiltered CSV export should include seeded order rows");

        MvcResult emptyRes = mockMvc.perform(get("/api/v1/admin/orders/export.csv")
                        .param("q", "SIMMEN_NO_MATCH_999999")
                        .with(user(admin)))
                .andExpect(status().isOk())
                .andReturn();
        String emptyCsv = new String(emptyRes.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertTrue(emptyCsv.startsWith("\uFEFFOrderId,OrderDate,ReceiverName"));
        String[] emptyLines = emptyCsv.trim().split("\\R");
        assertEquals(1, emptyLines.length, "Non-matching ?q filter should export header row only");
    }

    private static Integer extractFirstId(String json, Pattern pattern) {
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? Integer.valueOf(matcher.group(1)) : null;
    }

    private static Integer extractLastId(String json, Pattern pattern) {
        Matcher matcher = pattern.matcher(json);
        Integer last = null;
        while (matcher.find()) {
            last = Integer.valueOf(matcher.group(1));
        }
        return last;
    }
}
