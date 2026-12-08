package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.resource.ResourceUrlEncodingFilter;

import vn.simmen.config.CacheConfig.TtlConcurrentCache;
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
import vn.simmen.service.VoucherService;

@SpringBootTest
class ProductionHardeningTest {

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
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private VoucherService voucherService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearCounters();
        DefaultMockMvcBuilder builder = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity());
        context.getBeansOfType(ResourceUrlEncodingFilter.class).values().forEach(builder::addFilters);
        this.mockMvc = builder.build();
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
    void sitemapSecurityHeadersApi401AndProductSeoShouldWork() throws Exception {
        mockMvc.perform(get("/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/xml"))
                .andExpect(content().string(containsString("<urlset")))
                .andExpect(content().string(containsString("/home")))
                .andExpect(content().string(containsString("/products")))
                .andExpect(content().string(containsString("/product-detail/")));

        mockMvc.perform(get("/home"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().exists("Permissions-Policy"))
                .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self' https://cdn.jsdelivr.net")))
                .andExpect(header().string("Content-Security-Policy", containsString("object-src 'none'")))
                .andExpect(content().string(containsString("rel=\"preload\"")))
                .andExpect(content().string(containsString("/images_simmen/sp21-")))
                .andExpect(content().string(containsString("/assets/js/theme-init")))
                .andExpect(content().string(containsString("data-theme-set")))
                .andExpect(content().string(not(containsString("<script>"))))
                .andExpect(content().string(not(containsString("onclick="))))
                .andExpect(content().string(containsString("fetchpriority=\"high\"")))
                .andExpect(content().string(containsString("href=\"#main-content\"")))
                .andExpect(content().string(containsString("id=\"main-content\"")))
                .andExpect(content().string(containsString("aria-label=\"Điều hướng chính\"")))
                .andExpect(content().string(containsString("/assets/css/simmen-")));

        mockMvc.perform(get("/images_simmen/sp21.jpg"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/jpeg"));

        mockMvc.perform(post("/api/wishlist/toggle/1").with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mockMvc.perform(get("/product-detail/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("application/ld+json")))
                .andExpect(content().string(containsString("og:title")))
                .andExpect(content().string(containsString("rel=\"preload\"")))
                .andExpect(content().string(containsString("fetchpriority=\"high\"")));
    }

    @Test
    void adminOrdersShouldPaginateAndFilterByKeyword() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");

        mockMvc.perform(get("/admin/orders").session(adminSession)
                .param("keyword", "thuyen")
                .param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("orderPage", "orderQuantities"))
                .andExpect(content().string(containsString("@thuyen")));
    }

    @Test
    void cancelOrderByCustomerAndAdminShouldRefundVoucherQuota() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        Product p1 = productRepository.findById(1).orElseThrow();
        int stock1Before = p1.getStock();
        Voucher simmen50kBefore = voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow();
        int usedBefore = simmen50kBefore.getUsedCount();

        Integer custOrderId = null;
        Integer adminOrderId = null;
        try {
            ShoppingCart cart1 = new ShoppingCart();
            cart1.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "M", p1.getPrice(), 2, p1.getStock()));
            CheckoutRequest req = new CheckoutRequest();
            req.setReceiverName("Voucher Refund Test");
            req.setReceiverPhone("0901234567");
            req.setShippingAddress("TP. Huế");
            req.setVoucherCode("SIMMEN50K");

            Order custOrder = orderService.placeOrder(thuyen.getUserId(), cart1, req);
            custOrderId = custOrder.getOrderId();
            assertEquals(usedBefore + 1, voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow().getUsedCount());

            orderService.cancelOrderByCustomer(custOrderId, thuyen.getUserId());
            assertEquals(usedBefore, voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow().getUsedCount());
            assertEquals(stock1Before, productRepository.findById(1).orElseThrow().getStock());

            ShoppingCart cart2 = new ShoppingCart();
            cart2.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "L", p1.getPrice(), 2, p1.getStock()));
            Order adminOrder = orderService.placeOrder(thuyen.getUserId(), cart2, req);
            adminOrderId = adminOrder.getOrderId();
            assertEquals(usedBefore + 1, voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow().getUsedCount());

            orderService.updateOrderStatusByAdmin(adminOrderId, Order.STATUS_CANCELLED);
            assertEquals(usedBefore, voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow().getUsedCount());
            assertEquals(stock1Before, productRepository.findById(1).orElseThrow().getStock());
        } finally {
            if (custOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", custOrderId);
            }
            if (adminOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", adminOrderId);
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stock1Before);
            jdbcTemplate.update("UPDATE dbo.Vouchers SET usedCount = ? WHERE code = 'SIMMEN50K'", usedBefore);
        }
    }

    @Test
    void legacyMd5PasswordShouldAutoUpgradeToBcryptOnLogin() throws Exception {
        String tempUsername = "md5_upgrade_test";
        String rawPass = "testpass123";
        MessageDigest md = MessageDigest.getInstance("MD5");
        String md5Hash = String.format("%032x", new BigInteger(1, md.digest(rawPass.getBytes(StandardCharsets.UTF_8))));

        jdbcTemplate.update("DELETE FROM dbo.Users WHERE username = ?", tempUsername);
        jdbcTemplate.update(
                "INSERT INTO dbo.Users (username, password, fullName, phone, email, address, role, active) VALUES (?, ?, ?, ?, ?, ?, 0, 1)",
                tempUsername, md5Hash, "MD5 Upgrade Test", "0909998887", "md5_upgrade_test@simmen.vn", "TP. Huế");

        try {
            mockMvc.perform(post("/login").with(csrf())
                    .param("username", tempUsername)
                    .param("password", rawPass))
                    .andExpect(status().is3xxRedirection());

            User upgraded = userRepository.findByUsername(tempUsername).orElseThrow();
            assertTrue(
                    upgraded.getPassword().startsWith("$2a$") || upgraded.getPassword().startsWith("$2b$"),
                    "Expected BCrypt hash after login, got: " + upgraded.getPassword());
            assertTrue(passwordEncoder.matches(rawPass, upgraded.getPassword()));
        } finally {
            jdbcTemplate.update("DELETE FROM dbo.Users WHERE username = ?", tempUsername);
        }
    }

    @Test
    void uiCssTokensAndAdminConfirmMarkupShouldBeValid() throws Exception {
        String css = Files.readString(Paths.get("src/main/resources/static/assets/css/simmen.css"));
        assertTrue(css.contains(".btn-primary-simmen"));
        assertTrue(css.contains(".sm-kicker"));
        assertTrue(css.contains(".sm-admin-body"));
        assertTrue(css.contains(":root[data-theme=\"dark\"] .btn-light"));
        assertTrue(css.contains(":root[data-theme=\"dark\"] .badge-status-0"));

        MockHttpSession adminSession = loginAs("admin", "123");
        String editHtml = mockMvc.perform(get("/admin/products/1/edit").session(adminSession))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(editHtml.contains("sm-admin-body"));
        assertTrue(editHtml.contains("data-confirm=\"Xóa hoặc ẩn biến thể SKU này?\""));
        assertTrue(editHtml.contains("data-confirm=\"Xóa ảnh này khỏi thư viện?\""));
        assertTrue(!editHtml.contains("<button type=\"submit\" class=\"btn btn-outline-danger btn-sm py-0 px-2\"\n                                                            data-confirm="));
    }

    @Test
    void cspAndHstsHeadersShouldHoldAcrossStorefrontAndAdminWithoutInlineScripts() throws Exception {
        mockMvc.perform(get("/home").secure(true))
                .andExpect(status().isOk())
                .andExpect(header().string("Strict-Transport-Security", containsString("max-age=31536000")))
                .andExpect(header().string("Strict-Transport-Security", containsString("includeSubDomains")))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")));

        String productsHtml = mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(productsHtml.contains("data-auto-submit=\"true\""));
        assertTrue(!productsHtml.contains("onchange="));

        MockHttpSession adminSession = loginAs("admin", "123");
        String dashHtml = mockMvc.perform(get("/admin/dashboard").session(adminSession))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(dashHtml.contains("/assets/js/admin-dashboard"));
        assertTrue(!dashHtml.contains("<script>"));
    }

    @Test
    void accessibilityMobileBottomNavAndCartStackedLayoutShouldHold() throws Exception {
        String css = Files.readString(Paths.get("src/main/resources/static/assets/css/simmen.css"));
        assertTrue(css.contains(".size-option input[type=\"radio\"]:focus-visible + label"));
        assertTrue(!css.contains(".size-option input[type=\"radio\"] {\n    display: none;"));
        assertTrue(css.contains(".sm-cart-stacked"));
        assertTrue(css.contains("white-space: nowrap;"));
        assertTrue(css.contains("select.form-select::picker-icon"));
        assertTrue(css.contains("--sm-surface-subtle: #f3f4f6 !important;"));
        assertTrue(css.contains(":root[data-theme=\"dark\"] .bg-light"));
        assertTrue(css.contains(".sm-sticky-buy"));

        String homeHtml = mockMvc.perform(get("/home")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(homeHtml.contains("role=\"combobox\""));
        assertTrue(homeHtml.contains("aria-controls=\"smLiveSearchDropdown\""));
        assertTrue(homeHtml.contains("aria-pressed="));

        String detailHtml = mockMvc.perform(get("/product-detail/1")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(detailHtml.contains("aria-controls=\"desc-pane\""));
        assertTrue(detailHtml.contains("aria-selected=\"true\""));

        MockHttpSession userSession = loginAs("thuyen", "123");
        mockMvc.perform(post("/cart/add").session(userSession).with(csrf())
                        .param("productId", "1").param("size", "M").param("quantity", "1"))
                .andExpect(status().is3xxRedirection());

        String cartHtml = mockMvc.perform(get("/cart").session(userSession)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(cartHtml.contains("class=\"sm-storefront-body\""));
        assertTrue(cartHtml.contains("sm-cart-stacked"));
        assertTrue(cartHtml.contains("data-cart-step=\"1\""));

        String profileHtml = mockMvc.perform(get("/profile").session(userSession)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(profileHtml.contains("class=\"sm-storefront-body\""));
        assertTrue(mockMvc.perform(get("/login")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString().contains("class=\"sm-storefront-body\""));
        assertTrue(mockMvc.perform(get("/register")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString().contains("class=\"sm-storefront-body\""));
    }

    @Test
    void seoAbsoluteUrlsTtlCacheEvictionAndImgDimensionsShouldHold() throws Exception {
        String homeHtml = mockMvc.perform(get("/home")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(homeHtml.contains("<link rel=\"canonical\" href=\"http://localhost:8080/home\""));
        assertTrue(homeHtml.contains("<meta property=\"og:url\" content=\"http://localhost:8080/home\""));
        assertTrue(homeHtml.contains("<meta property=\"og:image\" content=\"http://localhost:8080/images_simmen/sp21.jpg\""));
        assertTrue(homeHtml.contains("width=\"370\" height=\"370\""));
        assertTrue(homeHtml.contains("width=\"400\" height=\"500\""));

        String detailHtml = mockMvc.perform(get("/product-detail/1")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(detailHtml.contains("<link rel=\"canonical\" href=\"http://localhost:8080/product-detail/1\""));
        assertTrue(detailHtml.contains("<meta property=\"og:url\" content=\"http://localhost:8080/product-detail/1\""));
        assertTrue(detailHtml.contains("<meta property=\"og:image\" content=\"http://localhost:8080/"));
        assertTrue(detailHtml.contains("\"url\":\"http://localhost:8080/product-detail/1\""));
        assertTrue(detailHtml.contains("\"image\":\"http://localhost:8080/"));
        assertTrue(detailHtml.contains("width=\"600\" height=\"750\""));

        String productsHtml = mockMvc.perform(get("/products")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(productsHtml.contains("width=\"400\" height=\"500\""));

        var robotsRes = mockMvc.perform(get("/robots.txt")).andExpect(status().isOk()).andReturn().getResponse();
        String robotsTxt = robotsRes.getContentAsString();
        assertTrue(robotsTxt.contains("Sitemap: http://localhost:8080/sitemap.xml"));
        assertTrue(robotsTxt.contains("Disallow: /notifications"));
        assertTrue(robotsTxt.contains("Disallow: /payment/"));
        assertTrue(String.valueOf(robotsRes.getHeader("Cache-Control")).contains("max-age=3600"));

        var sitemapRes = mockMvc.perform(get("/sitemap.xml")).andExpect(status().isOk()).andReturn().getResponse();
        assertTrue(sitemapRes.getContentAsString().contains("http://localhost:8080/vouchers"));
        assertTrue(String.valueOf(sitemapRes.getHeader("Cache-Control")).contains("max-age=3600"));

        assertTrue(cacheManager.getCache("categories") instanceof TtlConcurrentCache);
        assertTrue(cacheManager.getCache("publicVouchers") instanceof TtlConcurrentCache);

        cacheManager.getCache("publicVouchers").clear();
        assertTrue(!voucherService.getPublicVouchers().isEmpty());
        assertTrue(cacheManager.getCache("publicVouchers").get(org.springframework.cache.interceptor.SimpleKey.EMPTY) != null);

        // Saving/toggling voucher evicts publicVouchers cache
        Voucher v = voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow();
        try {
            voucherService.toggleActive(v.getVoucherId());
            assertTrue(cacheManager.getCache("publicVouchers").get(org.springframework.cache.interceptor.SimpleKey.EMPTY) == null);
        } finally {
            voucherService.toggleActive(v.getVoucherId());
        }

        // TTL expiry behavior
        TtlConcurrentCache shortTtlCache = new TtlConcurrentCache("shortTest", 25L);
        shortTtlCache.put("k", "v");
        assertEquals("v", shortTtlCache.get("k", String.class));
        Thread.sleep(45L);
        assertTrue(shortTtlCache.get("k") == null);
        shortTtlCache.evictExpiredEntries();
        assertEquals(0, ((java.util.Map<?, ?>) shortTtlCache.getNativeCache()).size());
    }

    @Test
    void buttonSystemCssAndLucideSvgTemplatesShouldComplyWithUiStandard() throws Exception {
        String css = Files.readString(Paths.get("src/main/resources/static/assets/css/simmen.css"));
        assertTrue(css.contains(".btn-primary,"));
        assertTrue(css.contains(".btn-secondary,"));
        assertTrue(css.contains(".btn-ghost {"));
        assertTrue(css.contains(".btn-danger,"));
        assertTrue(css.contains(".btn-icon {"));
        assertTrue(css.contains(".btn-back {"));
        assertTrue(css.contains("transform: scale(0.98)"));
        assertTrue(css.contains("transform: translateX(-2px)"));
        assertTrue(css.contains(":focus-visible"));
        assertTrue(!css.contains("[data-theme=\"light\"]"));
        assertTrue(!css.contains("--sm-text-muted"));

        String ordersHtml = Files.readString(Paths.get("src/main/resources/templates/orders.html"), StandardCharsets.UTF_8);
        assertTrue(ordersHtml.contains("sm-cart-stacked"));
        assertTrue(ordersHtml.contains("data-label=\"Mã đơn\""));

        String paymentHtml = Files.readString(Paths.get("src/main/resources/templates/payment.html"), StandardCharsets.UTF_8);
        assertTrue(paymentHtml.contains("btn btn-secondary btn-xs"));
        assertTrue(paymentHtml.contains("data-payment-expired-banner"));
        assertTrue(paymentHtml.contains("data-sandbox-confirm-btn"));
        assertTrue(!paymentHtml.contains("btn-dark"));

        String uiJs = Files.readString(Paths.get("src/main/resources/static/assets/js/simmen-ui.js"), StandardCharsets.UTF_8);
        assertTrue(uiJs.contains("Đã hết hạn"));
        assertTrue(uiJs.contains("img.width = 64;"));
        assertTrue(uiJs.contains("img.height = 80;"));
        assertTrue(uiJs.contains("img.width = 44;"));
        assertTrue(uiJs.contains("img.height = 54;"));

        String productsHtml = Files.readString(Paths.get("src/main/resources/templates/products.html"), StandardCharsets.UTF_8);
        assertTrue(!productsHtml.contains("btn-dark"));
        assertTrue(!productsHtml.contains("btn-outline-secondary"));
        assertTrue(!productsHtml.contains("bg-dark border-dark"));

        String detailTplHtml = Files.readString(Paths.get("src/main/resources/templates/product-detail.html"), StandardCharsets.UTF_8);
        assertTrue(!detailTplHtml.contains("btn-outline-dark"));

        String adminFormHtml = Files.readString(Paths.get("src/main/resources/templates/admin/product-form.html"), StandardCharsets.UTF_8);
        assertTrue(adminFormHtml.contains("name=\"colorHex\""));
        assertTrue(adminFormHtml.contains("name=\"priceOverride\""));

        String adminProductsHtml = Files.readString(Paths.get("src/main/resources/templates/admin/products.html"), StandardCharsets.UTF_8);
        assertTrue(adminProductsHtml.contains("id=\"main-content\""));
        assertTrue(adminProductsHtml.contains("aria-label=\"Trang trước\""));
        assertTrue(adminProductsHtml.contains("aria-label=\"Trang sau\""));

        String adminOrdersHtml = Files.readString(Paths.get("src/main/resources/templates/admin/orders.html"), StandardCharsets.UTF_8);
        assertTrue(adminOrdersHtml.contains("sm-admin-search-group"));
        assertTrue(!adminOrdersHtml.contains("style=\"min-width: 240px;\""));

        try (var stream = Files.walk(Paths.get("src/main/resources/templates"))) {
            for (var p : stream.filter(Files::isRegularFile)
                    .filter(f -> f.toString().endsWith(".html"))
                    .filter(f -> !f.toString().contains(java.io.File.separator + "mail" + java.io.File.separator))
                    .toList()) {
                String content = Files.readString(p, StandardCharsets.UTF_8);
                assertTrue(!content.contains("&laquo;"), "Raw &laquo; found in " + p);
                assertTrue(!content.contains("&raquo;"), "Raw &raquo; found in " + p);
                assertTrue(!content.contains("&larr;"), "Raw &larr; found in " + p);
                assertTrue(!content.contains("&rarr;"), "Raw &rarr; found in " + p);
                assertTrue(!content.contains("\u2190"), "Raw left arrow found in " + p);
                assertTrue(!content.contains("\u2192"), "Raw right arrow found in " + p);
                assertTrue(!content.contains("bootstrap-icons"), "Bootstrap Icons CDN found in " + p);
                assertTrue(!content.contains("class=\"bi "), "Legacy Bootstrap Icon <i> found in " + p);
                assertTrue(!content.contains("class=\"bi\""), "Legacy Bootstrap Icon <i> found in " + p);
            }
        }

        String detailHtml = mockMvc.perform(get("/product-detail/1")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(detailHtml.contains("class=\"btn btn-secondary btn-lg px-4\""));
        assertTrue(detailHtml.contains("class=\"btn btn-primary btn-primary-simmen btn-shimmer btn-lg px-4\""));

        MockHttpSession userSession = loginAs("thuyen", "123");
        mockMvc.perform(post("/cart/add").session(userSession).with(csrf())
                        .param("productId", "1").param("size", "M").param("quantity", "1"))
                .andExpect(status().is3xxRedirection());

        String cartHtml = mockMvc.perform(get("/cart").session(userSession)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(cartHtml.contains("class=\"btn-back\""));
        assertTrue(cartHtml.contains("viewBox=\"0 0 24 24\""));

        String checkoutHtml = mockMvc.perform(get("/checkout").session(userSession)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(checkoutHtml.contains("class=\"btn-back\""));
        assertTrue(checkoutHtml.contains("class=\"btn btn-secondary btn-sm\""));
        assertTrue(checkoutHtml.contains("<fieldset"));
        assertTrue(checkoutHtml.contains("<legend") && checkoutHtml.contains("Phương thức thanh toán</legend>"));

        String profileHtml = mockMvc.perform(get("/profile").session(userSession)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(profileHtml.contains("for=\"profileUsername\""));
        assertTrue(profileHtml.contains("id=\"profileUsername\""));
        assertTrue(profileHtml.contains("<h1 class=\"h4 fw-bold mb-1 simmen-heading\">Hồ sơ cá nhân</h1>"));

        for (String tpl : new String[]{
                "src/main/resources/templates/home.html",
                "src/main/resources/templates/admin/categories.html",
                "src/main/resources/templates/admin/order-detail.html",
                "src/main/resources/templates/admin/product-form.html",
                "src/main/resources/templates/admin/products.html",
                "src/main/resources/templates/admin/users.html"
        }) {
            String html = Files.readString(Paths.get(tpl), StandardCharsets.UTF_8);
            assertTrue(html.contains("<h1") && html.contains("simmen-heading"), "Missing simmen-heading on <h1> in " + tpl);
        }

        String simmenCss = Files.readString(Paths.get("src/main/resources/static/assets/css/simmen.css"), StandardCharsets.UTF_8);
        assertTrue(simmenCss.contains(".badge {\n    font-size: 0.75rem;") || simmenCss.contains(".badge {\r\n    font-size: 0.75rem;"));
        assertTrue(simmenCss.contains(".admin-topbar .sm-gold-text"));
        assertTrue(simmenCss.contains(".sm-admin-sidebar-label"));
        assertTrue(simmenCss.contains("background-color: #010002;"));
        assertTrue(simmenCss.contains(".sm-admin-body .bg-white.rounded-4 .table"));
        assertTrue(checkoutHtml.contains("text-success-emphasis"));
        assertTrue(checkoutHtml.contains("text-primary-emphasis"));
    }

    @Test
    void expiredVoucherShouldNotBeConsumedAtomically() {
        Voucher voucher = voucherRepository.findByCodeIgnoreCase("SIMMEN50K").orElseThrow();
        java.time.LocalDateTime originalExpiry = voucher.getExpiresAt();
        int usedBefore = voucher.getUsedCount();
        try {
            jdbcTemplate.update("UPDATE dbo.Vouchers SET expiresAt = ? WHERE voucherId = ?",
                    java.time.LocalDateTime.now().minusMinutes(5), voucher.getVoucherId());
            boolean consumed = voucherService.consumeVoucherAtomically(voucher);
            assertTrue(!consumed, "Expired voucher must not be consumed even when active and within limit");
            assertEquals(usedBefore, voucherRepository.findById(voucher.getVoucherId()).orElseThrow().getUsedCount());
        } finally {
            jdbcTemplate.update("UPDATE dbo.Vouchers SET expiresAt = ? WHERE voucherId = ?",
                    originalExpiry, voucher.getVoucherId());
        }
    }
}
