package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import vn.simmen.controller.GlobalExceptionHandler;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.dto.AdminUserView;
import vn.simmen.dto.CheckoutRequest;
import vn.simmen.dto.CurrentUserView;
import vn.simmen.dto.DashboardStats;
import vn.simmen.entity.Order;
import vn.simmen.entity.Product;
import vn.simmen.entity.User;
import vn.simmen.entity.Voucher;
import vn.simmen.model.CartItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.repository.OrderRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.service.OrderService;
import vn.simmen.service.StatsService;
import vn.simmen.service.UserService;
import vn.simmen.service.VoucherService;

@SpringBootTest
class AdminModuleTest {

    private static final byte[] VALID_PNG_BYTES = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private StatsService statsService;

    @Autowired
    private UserService userService;

    @Autowired
    private VoucherService voucherService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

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
    void rbacShouldEnforceAdminOnlyAccessAcrossAdminRoutes() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        MockHttpSession customerSession = loginAs("thuyen", "123");
        mockMvc.perform(get("/admin/dashboard").session(customerSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home?error=access_denied"));

        MockHttpSession adminSession = loginAs("admin", "123");
        mockMvc.perform(get("/admin/dashboard").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard Quản Trị SIMMEN")));
        mockMvc.perform(get("/admin/categories").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/products").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders").session(adminSession).param("keyword", "___EMPTY_NO_MATCH___"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalPages", 1));
        for (String adminSearchPath : new String[] { "/admin/orders", "/admin/users", "/admin/categories", "/admin/vouchers" }) {
            mockMvc.perform(get(adminSearchPath).session(adminSession).param("keyword", "%%"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/admin/users").session(adminSession)).andExpect(status().isOk());
    }

    @Test
    void statsServiceShouldLoadViewDailyRevenueTop5AndLowStock() {
        DashboardStats stats = statsService.getDashboardStats();
        assertEquals(4951000L, stats.totalCompletedRevenue());
        assertEquals(5, stats.topProducts().size());
        assertEquals(6L, stats.lowStockCount());
        assertTrue(stats.lowStockProducts().size() <= 20);
        assertTrue(stats.lowStockProducts().stream().allMatch(p -> Boolean.TRUE.equals(p.getActive())));
        assertFalse(stats.dailyRevenues().isEmpty());
        assertTrue(stats.dailyRevenues().size() <= 91);
    }

    @Test
    void categoryCrudShouldBlockDeleteWhenProductsExistAndAllowEmptyDelete() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");

        // Category #1 has 4 products -> blocked
        mockMvc.perform(post("/admin/categories/1/delete").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/categories?error=has_products"));

        Integer tempCatId = null;
        try {
            mockMvc.perform(post("/admin/categories/save").session(adminSession).with(csrf())
                    .param("categoryName", "Phụ kiện Test Admin")
                    .param("description", "Mô tả test"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/categories?msg=saved"));

            tempCatId = jdbcTemplate.queryForObject(
                    "SELECT categoryId FROM dbo.Categories WHERE categoryName = ?",
                    Integer.class, "Phụ kiện Test Admin");
            assertNotNull(tempCatId);

            mockMvc.perform(post("/admin/categories/" + tempCatId + "/delete").session(adminSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/categories?msg=deleted"));
            tempCatId = null;
        } finally {
            if (tempCatId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Categories WHERE categoryId = ?", tempCatId);
            }
        }
    }

    @Test
    void productUploadShouldRejectWebshellOrFakeMagicBytesAndAcceptValidPng() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");

        // 1. Reject .jsp webshell
        MockMultipartFile jspFile = new MockMultipartFile(
                "imageFile", "shell.jsp", "text/plain", "<% out.println(1); %>".getBytes());
        mockMvc.perform(multipart("/admin/products/save").file(jspFile).session(adminSession).with(csrf())
                .param("productName", "Sản phẩm Upload Xấu")
                .param("categoryId", "1")
                .param("price", "300000")
                .param("stock", "10")
                .param("sizeList", "M,L"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chỉ chấp nhận ảnh")));

        // 2. Reject spoofed .jpg with HTML bytes
        MockMultipartFile spoofedJpg = new MockMultipartFile(
                "imageFile", "evil.jpg", "image/jpeg", "<script>alert(1)</script>".getBytes());
        mockMvc.perform(multipart("/admin/products/save").file(spoofedJpg).session(adminSession).with(csrf())
                .param("productName", "Sản phẩm Spoof")
                .param("categoryId", "1")
                .param("price", "300000")
                .param("stock", "10")
                .param("sizeList", "M,L"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nội dung tệp không phải ảnh hợp lệ")));

        // 3. Accept valid PNG magic bytes
        MockMultipartFile validPng = new MockMultipartFile(
                "imageFile", "polo-test.png", "image/png", VALID_PNG_BYTES);
        Integer createdProductId = null;
        String storedImagePath = null;
        try {
            mockMvc.perform(multipart("/admin/products/save").file(validPng).session(adminSession).with(csrf())
                    .param("productName", "Áo Polo Upload Hợp Lệ")
                    .param("categoryId", "1")
                    .param("price", "350000")
                    .param("stock", "15")
                    .param("sizeList", "M,L,XL")
                    .param("active", "true"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products?msg=saved"));

            createdProductId = jdbcTemplate.queryForObject(
                    "SELECT TOP 1 productId FROM dbo.Products WHERE productName = ? ORDER BY productId DESC",
                    Integer.class, "Áo Polo Upload Hợp Lệ");
            assertNotNull(createdProductId);

            Product saved = productRepository.findById(createdProductId).orElseThrow();
            storedImagePath = saved.getImage();
            assertTrue(storedImagePath.startsWith("uploads/") && storedImagePath.endsWith(".png"));
            assertTrue(Files.exists(Paths.get(storedImagePath)));
        } finally {
            if (createdProductId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Products WHERE productId = ?", createdProductId);
            }
            if (storedImagePath != null) {
                Path p = Paths.get(storedImagePath);
                Files.deleteIfExists(p);
            }
        }
    }

    @Test
    void adminOrderStatusAndUserSelfLockProtectionShouldWorkProperly() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");
        User adminUser = userRepository.findByUsername("admin").orElseThrow();
        User hoangnam = userRepository.findByUsername("hoangnam").orElseThrow();
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();

        // 1. Self-lock blocked
        mockMvc.perform(post("/admin/users/" + adminUser.getUserId() + "/toggle-active")
                .session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users?error=self_lock"));
        assertTrue(userRepository.findById(adminUser.getUserId()).orElseThrow().getActive());

        // 2. Lock & unlock another customer
        try {
            mockMvc.perform(post("/admin/users/" + hoangnam.getUserId() + "/toggle-active")
                    .session(adminSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/users?msg=toggled"));
            assertFalse(userRepository.findById(hoangnam.getUserId()).orElseThrow().getActive());
        } finally {
            jdbcTemplate.update("UPDATE dbo.Users SET active = 1 WHERE userId = ?", hoangnam.getUserId());
        }

        // 3. Order lifecycle: 0 -> 1 -> 2, and invalid 2 -> 3 rejected; separate order 0 -> 3 restores stock
        int stock1Before = productRepository.findById(1).orElseThrow().getStock();
        Integer orderId1 = null;
        Integer orderId2 = null;
        try {
            Product p1 = productRepository.findById(1).orElseThrow();
            ShoppingCart cart1 = new ShoppingCart();
            cart1.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "L", p1.getPrice(), 1, p1.getStock()));
            CheckoutRequest req = new CheckoutRequest();
            req.setReceiverName("Admin Transition Test");
            req.setReceiverPhone("0901234567");
            req.setShippingAddress("TP. Huế");

            orderId1 = orderService.placeOrder(thuyen.getUserId(), cart1, req).getOrderId();

            mockMvc.perform(post("/admin/orders/" + orderId1 + "/status").session(adminSession).with(csrf())
                    .param("status", "1"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/orders/" + orderId1 + "?msg=status_updated"));
            mockMvc.perform(post("/admin/orders/" + orderId1 + "/status").session(adminSession).with(csrf())
                    .param("status", "2"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/orders/" + orderId1 + "?msg=status_updated"));
            assertEquals(Order.STATUS_COMPLETED, orderRepository.findById(orderId1).orElseThrow().getStatus());

            // Terminal state 2 -> 3 blocked
            mockMvc.perform(post("/admin/orders/" + orderId1 + "/status").session(adminSession).with(csrf())
                    .param("status", "3"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/orders/" + orderId1 + "?error=invalid_transition"));

            // Cancel 0 -> 3 restores stock
            ShoppingCart cart2 = new ShoppingCart();
            cart2.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "M", p1.getPrice(), 2, p1.getStock()));
            orderId2 = orderService.placeOrder(thuyen.getUserId(), cart2, req).getOrderId();
            assertEquals(stock1Before - 3, productRepository.findById(1).orElseThrow().getStock());

            mockMvc.perform(post("/admin/orders/" + orderId2 + "/status").session(adminSession).with(csrf())
                    .param("status", "3"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/orders/" + orderId2 + "?msg=status_updated"));
            assertEquals(stock1Before - 1, productRepository.findById(1).orElseThrow().getStock());
        } finally {
            if (orderId1 != null) {
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", orderId1);
                jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = stock + 1 WHERE productId = 1 AND size = 'L'");
            }
            if (orderId2 != null) {
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", orderId2);
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stock1Before);
        }
    }

    @Test
    void adminVouchersCsvExportAndActuatorHealthShouldWork() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/admin/vouchers").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SIMMEN50K")));

        // Verify R1.3 CurrentUserView & AdminUserView projections hide credentials
        mockMvc.perform(get("/home").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getModelAndView().getModel().get("currentUser") instanceof CurrentUserView));
        mockMvc.perform(get("/admin/users").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    Object listObj = result.getModelAndView().getModel().get("users");
                    assertTrue(listObj instanceof java.util.List<?> list && !list.isEmpty()
                            && list.get(0) instanceof AdminUserView);
                });

        // Verify @Valid VoucherForm rejects invalid input with model recovery without throwing 500
        mockMvc.perform(post("/admin/vouchers/save").session(adminSession).with(csrf())
                        .param("code", "")
                        .param("discountType", "FIXED")
                        .param("discountValue", "0")
                        .param("minOrderAmount", "0")
                        .param("usageLimit", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errorMessage", "voucherForm"));

        Integer createdVoucherId = null;
        try {
            mockMvc.perform(post("/admin/vouchers/save").session(adminSession).with(csrf())
                    .param("code", "TESTPRO20")
                    .param("discountType", "FIXED")
                    .param("discountValue", "20000")
                    .param("minOrderAmount", "100000")
                    .param("usageLimit", "10")
                    .param("expiresDate", "2027-12-31")
                    .param("active", "true"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/vouchers?msg=saved"));

            createdVoucherId = jdbcTemplate.queryForObject(
                    "SELECT voucherId FROM dbo.Vouchers WHERE code = 'TESTPRO20'", Integer.class);
            assertNotNull(createdVoucherId);

            mockMvc.perform(post("/admin/vouchers/" + createdVoucherId + "/toggle-active")
                    .session(adminSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/vouchers?msg=toggled"));
        } finally {
            if (createdVoucherId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Vouchers WHERE voucherId = ?", createdVoucherId);
            }
        }

        // CSV Export check + CSV formula injection defense
        mockMvc.perform(get("/admin/orders/export-csv").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("simmen-orders.csv")))
                .andExpect(content().string(containsString("OrderId,OrderDate,ReceiverName")));
    }

    @Test
    void globalExceptionHandlerAndAdminProductValidationRecoveryShouldWork() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");

        // 1. Editing existing product with validation error restores variants & galleryImages
        mockMvc.perform(multipart("/admin/products/save").session(adminSession).with(csrf())
                        .param("productId", "1")
                        .param("productName", "")
                        .param("categoryId", "1")
                        .param("price", "399000")
                        .param("stock", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("variants", "galleryImages", "categoryList"))
                .andExpect(content().string(containsString("SM-001")));

        // 2. Consolidated MethodArgumentTypeMismatchException handling across routes
        mockMvc.perform(get("/admin/orders/notanumber").session(adminSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders?error=not_found"));
        mockMvc.perform(get("/product-detail/notanumber"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products?error=not_found"));

        // 3. Unmapped route returns custom 404 view & gallery upload oversize preserves product context URL
        mockMvc.perform(get("/duong-dan-khong-ton-tai-simmen").session(adminSession))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("404")));

        GlobalExceptionHandler geh = new GlobalExceptionHandler();
        MockHttpServletRequest galleryReq = new MockHttpServletRequest("POST", "/admin/products/7/images/add");
        RedirectAttributesModelMap attrs = new RedirectAttributesModelMap();
        String target = geh.handleMaxUploadSize(galleryReq, new MaxUploadSizeExceededException(5_242_880L), attrs);
        assertEquals("redirect:/admin/products/7/edit?error=file_too_large#gallery-section", target);
    }

    @Test
    void lastAdminGuardSessionExpiryOnLockVoucherPercentCapAndVariantValidationShouldHold() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");
        User adminUser = userRepository.findByUsername("admin").orElseThrow();
        User hoangnam = userRepository.findByUsername("hoangnam").orElseThrow();

        // 1. Protect last active admin against locking or demoting (even from another admin ID)
        assertThrows(IllegalArgumentException.class, () -> userService.toggleUserActive(adminUser.getUserId(), 999_999));
        assertThrows(IllegalArgumentException.class, () -> userService.updateUserRole(adminUser.getUserId(), 0, 999_999));
        assertTrue(userRepository.findById(adminUser.getUserId()).orElseThrow().getActive());
        assertEquals(1, userRepository.findById(adminUser.getUserId()).orElseThrow().getRole());

        // 2. Locking active customer immediately expires their live session
        MockHttpSession customerSession = loginAs("hoangnam", "123");
        mockMvc.perform(get("/orders").session(customerSession))
                .andExpect(status().isOk());

        try {
            mockMvc.perform(post("/admin/users/" + hoangnam.getUserId() + "/toggle-active")
                            .session(adminSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/users?msg=toggled"));

            mockMvc.perform(get("/orders").session(customerSession))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error=locked"));
        } finally {
            jdbcTemplate.update("UPDATE dbo.Users SET active = 1 WHERE userId = ?", hoangnam.getUserId());
        }

        // 3. Reject PERCENT voucher > 100% and voucher code > 30 chars
        Voucher badPercent = new Voucher();
        badPercent.setCode("OVER100PCT");
        badPercent.setDiscountType("PERCENT");
        badPercent.setDiscountValue(150L);
        badPercent.setActive(true);
        assertThrows(IllegalArgumentException.class, () -> voucherService.saveVoucher(badPercent));

        String longCode = "VOUCHER_TOO_LONG_OVER_30_CHARS1";
        Voucher badLength = new Voucher();
        badLength.setCode(longCode);
        badLength.setDiscountType("FIXED");
        badLength.setDiscountValue(10_000L);
        badLength.setActive(true);
        assertThrows(IllegalArgumentException.class, () -> voucherService.saveVoucher(badLength));

        mockMvc.perform(post("/admin/vouchers/save").session(adminSession).with(csrf())
                        .param("code", longCode)
                        .param("discountType", "FIXED")
                        .param("discountValue", "10000")
                        .param("minOrderAmount", "0")
                        .param("usageLimit", "10"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("tối đa 30 ký tự")))
                .andExpect(content().string(containsString("is-invalid")));

        // 4. Reject invalid VariantForm (negative stock or invalid color hex)
        mockMvc.perform(post("/admin/products/1/variants/save").session(adminSession).with(csrf())
                        .param("sku", "BAD-VAR-NEG")
                        .param("size", "M")
                        .param("colorName", "Đen")
                        .param("stock", "-5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products/1/edit?error=variant_error#variants-section"));
    }

    @Test
    void adminUserRoleShouldEnforcePromoteDemoteSelfDemoteAndSessionExpiryOnDemote() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");
        User adminUser = userRepository.findByUsername("admin").orElseThrow();
        User hoangnam = userRepository.findByUsername("hoangnam").orElseThrow();

        try {
            // 1. Self-demote & invalid role value are rejected
            mockMvc.perform(post("/admin/users/" + adminUser.getUserId() + "/role")
                            .session(adminSession).with(csrf())
                            .param("role", "0"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/users?error=invalid_role"));
            assertEquals(1, userRepository.findById(adminUser.getUserId()).orElseThrow().getRole());

            mockMvc.perform(post("/admin/users/" + hoangnam.getUserId() + "/role")
                            .session(adminSession).with(csrf())
                            .param("role", "99"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/users?error=invalid_role"));

            // 2. Promote customer -> admin and confirm admin dashboard access
            mockMvc.perform(post("/admin/users/" + hoangnam.getUserId() + "/role")
                            .session(adminSession).with(csrf())
                            .param("role", "1"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/users?msg=role_updated"));
            assertEquals(1, userRepository.findById(hoangnam.getUserId()).orElseThrow().getRole());

            MockHttpSession promotedSession = loginAs("hoangnam", "123");
            mockMvc.perform(get("/admin/dashboard").session(promotedSession))
                    .andExpect(status().isOk());

            // 3. Demote secondary admin -> customer and verify active session expires immediately
            mockMvc.perform(post("/admin/users/" + hoangnam.getUserId() + "/role")
                            .session(adminSession).with(csrf())
                            .param("role", "0"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/users?msg=role_updated"));
            assertEquals(0, userRepository.findById(hoangnam.getUserId()).orElseThrow().getRole());

            mockMvc.perform(get("/admin/dashboard").session(promotedSession))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error=session_expired"));
        } finally {
            jdbcTemplate.update("UPDATE dbo.Users SET role = 0, active = 1 WHERE userId = ?", hoangnam.getUserId());
        }

        // 4. Reject gallery image altText > 150 chars cleanly before hitting DB column bound
        MockMultipartFile validPng = new MockMultipartFile(
                "imageFile", "alt-overflow.png", "image/png", VALID_PNG_BYTES);
        mockMvc.perform(multipart("/admin/products/1/images/add").file(validPng)
                        .session(adminSession).with(csrf())
                        .param("altText", "X".repeat(151)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products/1/edit?error=image_error#gallery-section"))
                .andExpect(flash().attributeExists("galleryErrorMessage"));
    }

    @Test
    void adminEdgeCasesAndStatsServiceShouldWork() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");

        // 1. /admin and /admin/ aliases render dashboard OK & dashboard script reacts to data-theme
        mockMvc.perform(get("/admin").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard Quản Trị SIMMEN")));
        mockMvc.perform(get("/admin/").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard Quản Trị SIMMEN")));
        mockMvc.perform(get("/assets/js/admin-dashboard.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-theme")))
                .andExpect(content().string(containsString("MutationObserver")));

        // 1b. Admin lists pagination & search (/admin/users, /admin/categories, /admin/vouchers)
        mockMvc.perform(get("/admin/users").param("keyword", "thuyen").param("page", "99").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(model().attribute("currentPage", 1))
                .andExpect(content().string(containsString("thuyen")))
                .andExpect(content().string(containsString("data-confirm=")));
        mockMvc.perform(get("/admin/categories").param("keyword", "Polo").param("page", "1").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Polo")))
                .andExpect(content().string(containsString("sm-badge-dark")));
        mockMvc.perform(get("/admin/vouchers").param("keyword", "VIP10").param("page", "1").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("VIP10")))
                .andExpect(content().string(containsString("data-confirm=")))
                .andExpect(content().string(containsString("maxlength=\"30\"")));

        // 2. Toggle non-existent product redirects with not_found
        mockMvc.perform(post("/admin/products/99999/toggle-active").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products?error=not_found"));

        // 3. Updating existing variantId to another variant's SKU rejects cleanly with flash message
        var product1Variants = jdbcTemplate.queryForList(
                "SELECT TOP 2 variantId, sku, size, colorName, stock FROM dbo.ProductVariants WHERE productId = 1 ORDER BY variantId ASC");
        assertTrue(product1Variants.size() >= 2);
        Number firstVariantId = (Number) product1Variants.get(0).get("variantId");
        String secondVariantSku = String.valueOf(product1Variants.get(1).get("sku"));
        mockMvc.perform(post("/admin/products/1/variants/save").session(adminSession).with(csrf())
                        .param("variantId", String.valueOf(firstVariantId.intValue()))
                        .param("sku", secondVariantSku)
                        .param("size", String.valueOf(product1Variants.get(0).get("size")))
                        .param("colorName", String.valueOf(product1Variants.get(0).get("colorName")))
                        .param("stock", String.valueOf(((Number) product1Variants.get(0).get("stock")).intValue())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products/1/edit?error=variant_error#variants-section"))
                .andExpect(flash().attributeExists("variantErrorMessage"));

        // 4. StatsService increments completedOrders and totalRevenue after order completion
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        int pointsBefore = thuyen.getLoyaltyPoints();
        Product p1 = productRepository.findById(1).orElseThrow();
        int stockBefore = p1.getStock();
        int lStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'L'", Integer.class);
        Integer createdOrderId = null;

        try {
            DashboardStats statsBefore = statsService.getDashboardStats();

            ShoppingCart cart = new ShoppingCart();
            cart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "L", p1.getPrice(), 1, p1.getStock()));
            CheckoutRequest req = new CheckoutRequest();
            req.setReceiverName("Stats Test");
            req.setReceiverPhone("0901234567");
            req.setShippingAddress("TP. Huế");

            Order order = orderService.placeOrder(thuyen.getUserId(), cart, req);
            createdOrderId = order.getOrderId();
            orderService.updateOrderStatusByAdmin(createdOrderId, Order.STATUS_SHIPPING);
            orderService.updateOrderStatusByAdmin(createdOrderId, Order.STATUS_COMPLETED);

            DashboardStats statsAfter = statsService.getDashboardStats();
            assertEquals(statsBefore.completedOrders() + 1, statsAfter.completedOrders());
            assertTrue(statsAfter.totalCompletedRevenue() >= statsBefore.totalCompletedRevenue() + p1.getPrice());
            assertFalse(statsAfter.topProducts().isEmpty());
        } finally {
            if (createdOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.LoyaltyTransactions WHERE orderId = ?", createdOrderId);
                jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE userId = ? AND linkUrl = ?",
                        thuyen.getUserId(), "/orders/" + createdOrderId);
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", createdOrderId);
            }
            jdbcTemplate.update("UPDATE dbo.Users SET loyaltyPoints = ? WHERE userId = ?", pointsBefore, thuyen.getUserId());
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE productId = 1 AND size = 'L'", lStockBefore);
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stockBefore);
        }
    }

    @Test
    void variantInlineUpdateAdminUserNotFoundAndUnpaidOnlineWarningShouldWork() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");

        // 1. AdminUserController distinguishes missing userId with error=not_found
        mockMvc.perform(post("/admin/users/999999/toggle-active").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users?error=not_found"));
        mockMvc.perform(post("/admin/users/999999/role").session(adminSession).with(csrf())
                        .param("role", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users?error=not_found"));

        // 2. AdminProductController /{id}/variants/{variantId}/update updates stock & priceOverride safely
        var firstVariant = jdbcTemplate.queryForMap(
                "SELECT TOP 1 variantId, stock, priceOverride FROM dbo.ProductVariants WHERE productId = 1 ORDER BY variantId ASC");
        Integer variantId = ((Number) firstVariant.get("variantId")).intValue();
        int origStock = ((Number) firstVariant.get("stock")).intValue();
        Number origOverride = (Number) firstVariant.get("priceOverride");
        int origProductStock = productRepository.findById(1).orElseThrow().getStock();

        try {
            mockMvc.perform(post("/admin/products/1/variants/" + variantId + "/update")
                            .session(adminSession).with(csrf())
                            .param("stock", "-1"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products/1/edit?error=variant_error#variants-section"));

            mockMvc.perform(post("/admin/products/1/variants/" + variantId + "/update")
                            .session(adminSession).with(csrf())
                            .param("stock", String.valueOf(origStock + 2))
                            .param("priceOverride", "450000")
                            .param("active", "true"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products/1/edit?msg=variant_saved#variants-section"));
            assertEquals(origStock + 2, jdbcTemplate.queryForObject(
                    "SELECT stock FROM dbo.ProductVariants WHERE variantId = ?", Integer.class, variantId));

            // 2b. Updating stock on an inactive variant without checking active preserves active = false and renders Đang ẩn badge
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET active = 0 WHERE variantId = ?", variantId);
            mockMvc.perform(get("/admin/products/1/edit").session(adminSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Đang ẩn")));

            mockMvc.perform(post("/admin/products/1/variants/" + variantId + "/update")
                            .session(adminSession).with(csrf())
                            .param("stock", String.valueOf(origStock + 1)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products/1/edit?msg=variant_saved#variants-section"));
            assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                    "SELECT active FROM dbo.ProductVariants WHERE variantId = ?", Boolean.class, variantId));
        } finally {
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ?, priceOverride = ?, active = 1 WHERE variantId = ?",
                    origStock, origOverride != null ? origOverride.longValue() : null, variantId);
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", origProductStock);
        }

        // 2c. /uploads/** serves public 7-day Cache-Control headers
        Path uploadDir = Paths.get("uploads");
        Files.createDirectories(uploadDir);
        Path probeFile = uploadDir.resolve("r5-cache-probe.txt");
        try {
            Files.writeString(probeFile, "ok");
            mockMvc.perform(get("/uploads/r5-cache-probe.txt"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", containsString("max-age=604800")));
        } finally {
            Files.deleteIfExists(probeFile);
        }

        // 2d. Saving product form when all variants are inactive preserves entered stock (does not reset to 0)
        Product pBeforeAllInactive = productRepository.findById(1).orElseThrow();
        try {
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET active = 0 WHERE productId = 1");
            mockMvc.perform(multipart("/admin/products/save").session(adminSession).with(csrf())
                            .param("productId", "1")
                            .param("productName", pBeforeAllInactive.getProductName())
                            .param("categoryId", String.valueOf(pBeforeAllInactive.getCategory().getCategoryId()))
                            .param("price", String.valueOf(pBeforeAllInactive.getPrice()))
                            .param("stock", "17")
                            .param("sizeList", pBeforeAllInactive.getSizeList())
                            .param("description", pBeforeAllInactive.getDescription())
                            .param("existingImage", pBeforeAllInactive.getImage())
                            .param("active", "true"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products?msg=saved"));
            assertEquals(17, productRepository.findById(1).orElseThrow().getStock());
        } finally {
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET active = 1 WHERE productId = 1");
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", origProductStock);
        }

        // 3. OrderService.updateOrderStatusByAdmin warns when advancing unpaid online order
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        Product p1 = productRepository.findById(1).orElseThrow();
        int p1StockBefore = p1.getStock();
        int mStockBefore = jdbcTemplate.queryForObject(
                "SELECT TOP 1 stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'", Integer.class);
        Integer onlineOrderId = null;
        try {
            ShoppingCart cart = new ShoppingCart();
            cart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "M", p1.getPrice(), 1, p1.getStock()));
            CheckoutRequest req = new CheckoutRequest();
            req.setReceiverName("Unpaid Online Admin Warn");
            req.setReceiverPhone("0901234567");
            req.setShippingAddress("TP. Huế");
            req.setPaymentMethod("VIETQR");

            Order order = orderService.placeOrder(thuyen.getUserId(), cart, req);
            onlineOrderId = order.getOrderId();

            mockMvc.perform(get("/admin/orders/" + onlineOrderId).session(adminSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("hiện chưa xác nhận thanh toán")));

            mockMvc.perform(post("/admin/orders/" + onlineOrderId + "/status")
                            .session(adminSession).with(csrf())
                            .param("status", "1"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/orders/" + onlineOrderId + "?msg=status_updated&warn=unpaid_online"));

            mockMvc.perform(get("/admin/orders/" + onlineOrderId)
                            .param("msg", "status_updated")
                            .param("warn", "unpaid_online")
                            .session(adminSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("chưa ghi nhận trạng thái Đã thanh toán")));
        } finally {
            if (onlineOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE linkUrl = ?", "/orders/" + onlineOrderId);
                jdbcTemplate.update("DELETE FROM dbo.PaymentTransactions WHERE orderId = ?", onlineOrderId);
                jdbcTemplate.update("DELETE FROM dbo.OrderDetails WHERE orderId = ?", onlineOrderId);
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", onlineOrderId);
            }
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE productId = 1 AND size = 'M'", mStockBefore);
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", p1StockBefore);
        }
    }

    @Test
    void adminCategoryValidationEditIdAndOrderNotFoundCsvFormulaEscapeShouldWork() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");

        // 1. AdminCategoryController: editId loads form, invalid editId recovers, blank name fails validation, missing delete returns not_found
        mockMvc.perform(get("/admin/categories").param("editId", "1").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cập nhật danh mục #1")));

        mockMvc.perform(get("/admin/categories").param("editId", "99999").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thêm danh mục mới")));

        mockMvc.perform(post("/admin/categories/save").session(adminSession).with(csrf())
                        .param("categoryName", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("is-invalid")));

        mockMvc.perform(post("/admin/categories/99999/delete").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/categories?error=not_found"));

        // 2. AdminOrderController: not_found branches + CSV formula injection escape (=, +, -, @)
        mockMvc.perform(get("/admin/orders/99999").session(adminSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders?error=not_found"));

        mockMvc.perform(post("/admin/orders/99999/status").session(adminSession).with(csrf())
                        .param("status", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders?error=not_found"));

        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        Product p1 = productRepository.findById(1).orElseThrow();
        int p1StockBefore = p1.getStock();
        int mStockBefore = jdbcTemplate.queryForObject(
                "SELECT TOP 1 stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'", Integer.class);
        Integer csvOrderId = null;
        try {
            ShoppingCart cart = new ShoppingCart();
            cart.getItems().add(new CartItem(1, p1.getProductName(), p1.getImage(), "M", p1.getPrice(), 1, p1.getStock()));
            CheckoutRequest req = new CheckoutRequest();
            req.setReceiverName("=CMD|'/C calc'!A0");
            req.setReceiverPhone("0901234567");
            req.setShippingAddress("+120 @SUM(A1)");
            Order order = orderService.placeOrder(thuyen.getUserId(), cart, req);
            csvOrderId = order.getOrderId();

            mockMvc.perform(get("/admin/orders/export-csv").session(adminSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("\"'=CMD|'/C calc'!A0\"")))
                    .andExpect(content().string(containsString("\"'+120 @SUM(A1)\"")));

            mockMvc.perform(get("/admin/orders").session(adminSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Thanh toán khi nhận")));
            mockMvc.perform(get("/admin/orders/" + csvOrderId).session(adminSession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Thanh toán khi nhận")));
        } finally {
            if (csvOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE linkUrl = ?", "/orders/" + csvOrderId);
                jdbcTemplate.update("DELETE FROM dbo.OrderDetails WHERE orderId = ?", csvOrderId);
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", csvOrderId);
            }
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE productId = 1 AND size = 'M'", mStockBefore);
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", p1StockBefore);
        }
    }

    @Test
    void voucherUsageLimitGuardDuplicateVariantComboGuardAndProductStockSyncShouldHold() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");

        // 1. Voucher usageLimit < usedCount returns localized error without HTTP 500
        String voucherCode = "R4LIMITTEST";
        Integer createdVoucherId = null;
        try {
            jdbcTemplate.update(
                    "INSERT INTO dbo.Vouchers (code, discountType, discountValue, minOrderAmount, usageLimit, usedCount, active) "
                            + "VALUES (?, 'FIXED', 50000, 0, 10, 5, 1)",
                    voucherCode);
            createdVoucherId = jdbcTemplate.queryForObject(
                    "SELECT voucherId FROM dbo.Vouchers WHERE code = ?", Integer.class, voucherCode);
            assertNotNull(createdVoucherId);

            mockMvc.perform(post("/admin/vouchers/save").session(adminSession).with(csrf())
                    .param("voucherId", String.valueOf(createdVoucherId))
                    .param("code", voucherCode)
                    .param("discountType", "FIXED")
                    .param("discountValue", "50000")
                    .param("minOrderAmount", "0")
                    .param("usageLimit", "3")
                    .param("active", "true"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("không được nhỏ hơn số lượt đã sử dụng (5)")));
        } finally {
            if (createdVoucherId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Vouchers WHERE voucherId = ?", createdVoucherId);
            }
        }

        // 2. Duplicate (productId, size, colorName) on Variant save returns localized redirect error without HTTP 500
        var existingVariant = jdbcTemplate.queryForMap(
                "SELECT TOP 1 size, colorName FROM dbo.ProductVariants WHERE productId = 1 ORDER BY variantId ASC");
        String existingSize = String.valueOf(existingVariant.get("size"));
        String existingColor = String.valueOf(existingVariant.get("colorName"));
        mockMvc.perform(post("/admin/products/1/variants/save").session(adminSession).with(csrf())
                .param("sku", "R4-DUP-COMBO-TEST")
                .param("size", existingSize.toLowerCase())
                .param("colorName", existingColor)
                .param("colorHex", "#141216")
                .param("stock", "4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products/1/edit?error=variant_error#variants-section"))
                .andExpect(flash().attributeExists("variantErrorMessage"));

        // 3. Editing existing product with variants reconciles Products.stock with SUM(active variants)
        Product p1Before = productRepository.findById(1).orElseThrow();
        int expectedVariantStockSum = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(stock), 0) FROM dbo.ProductVariants WHERE productId = 1 AND active = 1",
                Integer.class);
        try {
            mockMvc.perform(multipart("/admin/products/save").session(adminSession).with(csrf())
                    .param("productId", "1")
                    .param("productName", p1Before.getProductName())
                    .param("categoryId", String.valueOf(p1Before.getCategory().getCategoryId()))
                    .param("price", String.valueOf(p1Before.getPrice()))
                    .param("stock", "999")
                    .param("sizeList", p1Before.getSizeList())
                    .param("description", p1Before.getDescription() != null ? p1Before.getDescription() : "")
                    .param("existingImage", p1Before.getImage())
                    .param("active", String.valueOf(Boolean.TRUE.equals(p1Before.getActive()))))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products?msg=saved"));

            assertEquals(expectedVariantStockSum, productRepository.findById(1).orElseThrow().getStock());
        } finally {
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ?, sizeList = ? WHERE productId = 1",
                    p1Before.getStock(), p1Before.getSizeList());
        }
    }

    @Test
    void variantPriceOverrideCapAndUnifiedParsePageAndOverflowGuardShouldHold() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "123");
        MockHttpSession customerSession = loginAs("thuyen", "123");

        // 1. VariantForm & VariantStockUpdateRequest enforce priceOverride <= 1_000_000_000L
        Integer firstVariantId = jdbcTemplate.queryForObject(
                "SELECT TOP 1 variantId FROM dbo.ProductVariants WHERE productId = 1 ORDER BY variantId ASC",
                Integer.class);
        assertNotNull(firstVariantId);

        mockMvc.perform(post("/admin/products/1/variants/save").session(adminSession).with(csrf())
                .param("sku", "R4-MAX-PRICE-SAVE")
                .param("size", "XL")
                .param("colorName", "Titan")
                .param("colorHex", "#141216")
                .param("stock", "2")
                .param("priceOverride", "1000000001"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products/1/edit?error=variant_error#variants-section"))
                .andExpect(flash().attribute("variantErrorMessage", containsString("1.000.000.000đ")));

        mockMvc.perform(post("/admin/products/1/variants/" + firstVariantId + "/update")
                .session(adminSession).with(csrf())
                .param("stock", "5")
                .param("priceOverride", "1000000001")
                .param("active", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products/1/edit?error=variant_error#variants-section"))
                .andExpect(flash().attribute("variantErrorMessage", containsString("1.000.000.000đ")));

        // 2. Non-numeric and overflow page params clamp gracefully via PaginationUtils.parsePage
        for (String pageVal : new String[] { "abc", "-3", "999999999999999999" }) {
            for (String userPath : new String[] { "/orders", "/wishlist", "/notifications" }) {
                mockMvc.perform(get(userPath).session(customerSession).param("page", pageVal))
                        .andExpect(status().isOk());
            }
            for (String adminPath : new String[] {
                    "/admin/orders", "/admin/products", "/admin/users", "/admin/categories", "/admin/vouchers"
            }) {
                mockMvc.perform(get(adminPath).session(adminSession).param("page", pageVal))
                        .andExpect(status().isOk());
            }
        }

        // 3. String-parsed filter/edit params degrade gracefully and path type mismatches redirect accurately
        mockMvc.perform(get("/admin/categories").session(adminSession).param("editId", "invalid"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/vouchers").session(adminSession).param("editId", "invalid"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders/invalid").session(adminSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders?error=not_found"));
        mockMvc.perform(get("/admin/products/invalid/edit").session(adminSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products?error=not_found"));
    }
}
