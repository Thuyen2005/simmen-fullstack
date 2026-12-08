package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class StorefrontApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CacheManager cacheManager;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void suggestAndQuickViewShouldReturnSafeJson() throws Exception {
        mockMvc.perform(get("/api/products/suggest").param("q", "Polo"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=60")))
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[*].productName", hasItem(containsString("Polo"))));

        mockMvc.perform(get("/api/products/suggest").param("q", ""))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=60")))
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/products/1/quick-view"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=60")))
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.sizes", hasSize(greaterThan(0))));

        mockMvc.perform(get("/api/products/99999/quick-view"))
                .andExpect(status().isNotFound());
    }

    @Test
    void ajaxCartLifecycleShouldRequireCsrfAndSyncSessionTotals() throws Exception {
        mockMvc.perform(post("/api/cart/add")
                .param("productId", "1")
                .param("size", "M")
                .param("quantity", "1"))
                .andExpect(status().isForbidden());

        MockHttpSession session = new MockHttpSession();

        // Add product #1 (399,000đ) -> remaining for 500k freeship = 101,000đ
        mockMvc.perform(post("/api/cart/add").session(session).with(csrf())
                .param("productId", "1")
                .param("size", "XL")
                .param("quantity", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ADDED"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.totalAmount").value(399000))
                .andExpect(jsonPath("$.shippingFee").value(30000))
                .andExpect(jsonPath("$.remainingForFreeship").value(101000));

        // Update qty to 2 (798,000đ) -> freeship unlocked!
        mockMvc.perform(post("/api/cart/update").session(session).with(csrf())
                .param("key", "1_XL")
                .param("quantity", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalAmount").value(798000))
                .andExpect(jsonPath("$.shippingFee").value(0))
                .andExpect(jsonPath("$.remainingForFreeship").value(0))
                .andExpect(jsonPath("$.freeshipPercent").value(100));

        // Remove item -> empty cart
        mockMvc.perform(post("/api/cart/remove").session(session).with(csrf())
                .param("key", "1_XL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void apiShouldRejectExcessiveCartQuantityAndClampSuggestQueryLength() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/api/cart/add").session(session).with(csrf())
                .param("productId", "1")
                .param("size", "XL")
                .param("quantity", String.valueOf(Integer.MAX_VALUE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("INVALID"));

        String oversizedQuery = "a".repeat(250);
        mockMvc.perform(get("/api/products/suggest").param("q", oversizedQuery))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void apiCartShouldSupportGetEdgeInputsVariantIdAndStockCapOnUpdate() throws Exception {
        MockHttpSession session = new MockHttpSession();

        // 1. GET /api/cart on empty session
        mockMvc.perform(get("/api/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.shippingFee").value(0));

        // 2. POST /api/cart/add with quantity <= 0 returns 400 INVALID
        mockMvc.perform(post("/api/cart/add").session(session).with(csrf())
                        .param("productId", "1")
                        .param("quantity", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("INVALID"));

        // 3. POST /api/cart/add with non-existent product returns OUT_OF_STOCK
        mockMvc.perform(post("/api/cart/add").session(session).with(csrf())
                        .param("productId", "99999")
                        .param("quantity", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OUT_OF_STOCK"));

        // 4. POST /api/cart/add with explicit variantId & POST /api/cart/update exceeding stock
        var variantRepo = context.getBean(vn.simmen.repository.ProductVariantRepository.class);
        var varM = variantRepo
                .findFirstByProduct_ProductIdAndSizeIgnoreCaseAndActiveTrueOrderByVariantIdAsc(1, "M")
                .orElseThrow();
        mockMvc.perform(post("/api/cart/add").session(session).with(csrf())
                        .param("productId", "1")
                        .param("variantId", String.valueOf(varM.getVariantId()))
                        .param("quantity", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ADDED"))
                .andExpect(jsonPath("$.items[0].variantId").value(varM.getVariantId()));

        mockMvc.perform(post("/api/cart/update").session(session).with(csrf())
                        .param("key", "1_M")
                        .param("quantity", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CAPPED_TO_STOCK"))
                .andExpect(jsonPath("$.totalItems").value(varM.getStock()));

        // 5. Voucher validate clamps oversized subtotal without BigDecimal/long overflow
        mockMvc.perform(get("/api/vouchers/validate")
                        .param("code", "VIP10")
                        .param("subtotal", String.valueOf(Long.MAX_VALUE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.discountAmount").value(150000));

        // 6. Quick-view variants + sticky buy bar + cart sync helpers present in simmen-ui.js
        mockMvc.perform(get("/assets/js/simmen-ui.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("smStickyDetailPrice")))
                .andExpect(content().string(containsString("syncQuickViewSelection")))
                .andExpect(content().string(containsString("parseApiJsonResponse")))
                .andExpect(content().string(containsString("syncCartPageFromPayload")));

        // 7. Cart API returns and consumes syncNotices from session
        session.setAttribute(vn.simmen.service.CartService.CART_SYNC_NOTICES_SESSION_KEY,
                java.util.List.of("Sản phẩm thử nghiệm vừa điều chỉnh tồn kho."));
        mockMvc.perform(get("/api/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncNotices[0]").value("Sản phẩm thử nghiệm vừa điều chỉnh tồn kho."));
        mockMvc.perform(get("/api/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncNotices", hasSize(0)));

        // 8. Localized A11y close labels & updated COD/payment wording
        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("aria-label=\"Close\""))));
    }

    @Test
    void externalS3AssetUrlsShouldRenderWithoutLeadingSlashInTemplates() throws Exception {
        var newestRow = jdbcTemplate.queryForMap(
                "SELECT TOP 1 productId, image FROM dbo.Products WHERE active = 1 ORDER BY createdAt DESC, productId DESC");
        int targetPid = ((Number) newestRow.get("productId")).intValue();
        String origImage = String.valueOf(newestRow.get("image"));
        String s3Url = "https://cdn.example.com/simmen-s3-test.webp";
        try {
            jdbcTemplate.update("UPDATE dbo.Products SET image = ? WHERE productId = ?", s3Url, targetPid);
            var homeCache = cacheManager.getCache("homeCatalog");
            if (homeCache != null) {
                homeCache.clear();
            }

            MockHttpSession customerSession = new MockHttpSession();
            mockMvc.perform(post("/cart/add").session(customerSession).with(csrf())
                    .param("productId", String.valueOf(targetPid))
                    .param("size", "M")
                    .param("qty", "1"))
                    .andExpect(status().is3xxRedirection());

            MockHttpSession adminSession = new MockHttpSession();
            mockMvc.perform(post("/login").session(adminSession).with(csrf())
                    .param("username", "admin")
                    .param("password", "123"))
                    .andExpect(status().is3xxRedirection());

            for (String path : new String[] { "/home", "/products", "/product-detail/" + targetPid }) {
                mockMvc.perform(get(path))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("src=\"" + s3Url + "\"")))
                        .andExpect(content().string(org.hamcrest.Matchers.not(containsString("/https://"))));
            }
            mockMvc.perform(get("/cart").session(customerSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("src=\"" + s3Url + "\"")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("/https://"))));

            for (String adminPath : new String[] { "/admin/products", "/admin/products/" + targetPid + "/edit" }) {
                mockMvc.perform(get(adminPath).session(adminSession))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("src=\"" + s3Url + "\"")))
                        .andExpect(content().string(org.hamcrest.Matchers.not(containsString("/https://"))));
            }
        } finally {
            jdbcTemplate.update("UPDATE dbo.Products SET image = ? WHERE productId = ?", origImage, targetPid);
            var homeCache = cacheManager.getCache("homeCatalog");
            if (homeCache != null) {
                homeCache.clear();
            }
        }
    }

    @Test
    void cartAddAndSyncShouldKeepItemKeyInSyncAndProductDetailShouldIgnoreForgedHost() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/api/cart/add").session(session).with(csrf())
                        .param("productId", "1")
                        .param("size", "M")
                        .param("quantity", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ADDED"))
                .andExpect(jsonPath("$.items[0].key").value("1_M"));

        mockMvc.perform(get("/product-detail/1").header("Host", "evil.attacker.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("http://localhost:8080/product-detail/1")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("evil.attacker.com"))));
    }

    @Test
    void apiExceptionHandlerShouldNormalizeBadParamsAndInternalErrorsToJson() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").session(session).with(csrf())
                        .param("username", "thuyen")
                        .param("password", "123"))
                .andExpect(status().is3xxRedirection());

        // Missing required parameter -> MissingServletRequestParameterException -> 400 INVALID_PARAMETER
        mockMvc.perform(post("/api/cart/add").session(session).with(csrf())
                        .param("quantity", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        // Invalid path variable type -> MethodArgumentTypeMismatchException -> 400 INVALID_PARAMETER
        mockMvc.perform(post("/api/wishlist/toggle/abc").session(session).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        // Direct ApiExceptionHandler checks for IllegalArgumentException & unhandled RuntimeException
        var handler = new vn.simmen.controller.api.ApiExceptionHandler();
        var badReq = handler.handleBadRequest(new IllegalArgumentException("Số lượng không hợp lệ"));
        assertEquals(400, badReq.getStatusCode().value());
        assertEquals("BAD_REQUEST", badReq.getBody().error());
        assertEquals("Số lượng không hợp lệ", badReq.getBody().message());

        var internalErr = handler.handleUnhandled(new IllegalStateException("Sensitive DB leak"));
        assertEquals(500, internalErr.getStatusCode().value());
        assertEquals("INTERNAL_ERROR", internalErr.getBody().error());
        assertEquals("Hệ thống đang bận, vui lòng thử lại sau.", internalErr.getBody().message());
    }

    @Test
    void movedPaymentNotificationApisAndStringParsedFiltersShouldWorkSafely() throws Exception {
        // 1. Payment status JSON API now sits under ApiExceptionHandler -> 400 JSON on invalid orderId
        MockHttpSession userSession = new MockHttpSession();
        mockMvc.perform(post("/login").session(userSession).with(csrf())
                        .param("username", "thuyen")
                        .param("password", "123"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/api/payments/1/status"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/payments/abc/status").session(userSession))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));

        mockMvc.perform(get("/api/payments/999999/status").session(userSession))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // 2. Notification read-all API returns JSON 401 when unauthenticated, 403 without CSRF, and 200 when logged in
        mockMvc.perform(post("/api/notifications/read-all"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mockMvc.perform(post("/api/notifications/read-all").with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(post("/api/notifications/read-all").session(userSession).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));

        // 3. Invalid/boundary reviewPage & status query strings gracefully fall back without 302 redirect
        for (String badPage : new String[] { "abc", "-3", "999" }) {
            mockMvc.perform(get("/product-detail/1").param("reviewPage", badPage))
                    .andExpect(status().isOk());
        }
        for (String badStatus : new String[] { "abc", "-1", "99" }) {
            mockMvc.perform(get("/orders").session(userSession).param("status", badStatus))
                    .andExpect(status().isOk());
        }

        MockHttpSession adminSession = new MockHttpSession();
        mockMvc.perform(post("/login").session(adminSession).with(csrf())
                        .param("username", "admin")
                        .param("password", "123"))
                .andExpect(status().is3xxRedirection());
        for (String badStatus : new String[] { "abc", "-1", "99" }) {
            mockMvc.perform(get("/admin/orders").session(adminSession).param("status", badStatus))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/admin/orders/1/status").session(adminSession).with(csrf()).param("status", "abc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/admin/orders/1?error=invalid_transition"));
        mockMvc.perform(get("/admin/products").session(adminSession).param("cid", "abc"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/categories").session(adminSession).param("editId", "abc"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/vouchers").session(adminSession).param("editId", "abc"))
                .andExpect(status().isOk());
    }
}
