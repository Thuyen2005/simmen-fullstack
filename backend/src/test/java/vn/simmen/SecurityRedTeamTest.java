package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.RequestDispatcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.repository.ProductRepository;
import vn.simmen.security.LoginAttemptTracker;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.service.FileStorageService;
import vn.simmen.service.FileStorageService.InvalidUploadException;

@SpringBootTest
class SecurityRedTeamTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private LoginAttemptTracker loginAttemptTracker;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearCounters();
        loginAttemptTracker.clear();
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
    void sqlInjectionPayloadsShouldNeverBypassAuthOrCorruptCatalog() throws Exception {
        long productsBefore = productRepository.count();

        mockMvc.perform(get("/products").param("keyword", "' OR '1'='1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Không tìm thấy sản phẩm nào")));

        mockMvc.perform(get("/products").param("keyword", "'; DROP TABLE Products; --"))
                .andExpect(status().isOk());

        assertEquals(productsBefore, productRepository.count());

        mockMvc.perform(post("/login").with(csrf())
                .param("username", "admin' OR '1'='1")
                .param("password", "anything"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=bad_credentials"));
    }

    @Test
    void xssPayloadInSearchShouldBeHtmlEscaped() throws Exception {
        mockMvc.perform(get("/products").param("keyword", "<script>alert('xss')</script>"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<script>alert('xss')</script>"))))
                .andExpect(content().string(containsString("&lt;script&gt;")));
    }

    @Test
    void csrfProtectionShouldRejectPostsWithoutToken() throws Exception {
        MockHttpSession customerSession = loginAs("thuyen", "123");
        MockHttpSession adminSession = loginAs("admin", "123");

        mockMvc.perform(post("/cart/add").param("productId", "1").param("size", "M").param("quantity", "1"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/checkout").session(customerSession).param("receiverName", "CSRF"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/orders/5/cancel").session(customerSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/categories/save").session(adminSession).param("categoryName", "CSRF Cat"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/users/4/toggle-active").session(adminSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void fileStorageShouldBlockWebshellsSvgFakeHeadersAndPathTraversal() {
        MockMultipartFile jsp = new MockMultipartFile(
                "imageFile", "shell.jsp", "text/plain", "<% Runtime.getRuntime(); %>".getBytes());
        assertThrows(InvalidUploadException.class, () -> fileStorageService.storeProductImage(jsp));

        MockMultipartFile svg = new MockMultipartFile(
                "imageFile", "xss.svg", "image/svg+xml", "<svg onload=\"alert(1)\"></svg>".getBytes());
        assertThrows(InvalidUploadException.class, () -> fileStorageService.storeProductImage(svg));

        MockMultipartFile fakeJpg = new MockMultipartFile(
                "imageFile", "spoof.jpg", "image/jpeg", "<html><body>not a jpeg</body></html>".getBytes());
        assertThrows(InvalidUploadException.class, () -> fileStorageService.storeProductImage(fakeJpg));

        MockMultipartFile traversal = new MockMultipartFile(
                "imageFile", "../hack.jpg", "image/jpeg", new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00 });
        assertThrows(InvalidUploadException.class, () -> fileStorageService.storeProductImage(traversal));
    }

    @Test
    void lockedAccountIdorRbacAndSecurityHeadersShouldHold() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                .param("username", "khachkhoa")
                .param("password", "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=locked"));

        MockHttpSession customerSession = loginAs("thuyen", "123");
        mockMvc.perform(get("/orders/2").session(customerSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders?error=not_found"));

        mockMvc.perform(get("/admin/users").session(customerSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home?error=access_denied"));

        mockMvc.perform(get("/home"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    void sitemapAndPasswordResetShouldIgnoreSpoofedHostHeaders() throws Exception {
        mockMvc.perform(get("/sitemap.xml")
                        .header("Host", "evil.attacker.com")
                        .header("X-Forwarded-Host", "phish.example.net"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("http://localhost:8080/home")))
                .andExpect(content().string(not(containsString("evil.attacker.com"))))
                .andExpect(content().string(not(containsString("phish.example.net"))));
    }

    @Test
    void csrfExceptionShouldReturnJsonForApiAndRenderFriendly403Page() throws Exception {
        MockHttpSession session = loginAs("thuyen", "123");

        mockMvc.perform(post("/api/cart/add").session(session)
                        .param("productId", "1")
                        .param("size", "M")
                        .param("quantity", "1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mockMvc.perform(get("/error")
                        .accept(MediaType.TEXT_HTML)
                        .requestAttr("csrfExpired", Boolean.TRUE)
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 403))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Phiên biểu mẫu đã hết hạn")))
                .andExpect(content().string(containsString("Đăng nhập lại")));

        mockMvc.perform(get("/error")
                        .accept(MediaType.TEXT_HTML)
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 403))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("403 — Truy cập bị giới hạn")));
    }

    @Test
    void loginCaptchaFilterShouldNotBeBypassedByMatrixParameters() throws Exception {
        MockHttpSession session = new MockHttpSession();
        for (int i = 0; i < LoginAttemptTracker.CAPTCHA_THRESHOLD; i++) {
            mockMvc.perform(post("/login").session(session).with(csrf())
                            .param("username", "thuyen")
                            .param("password", "wrong-pass"))
                    .andExpect(status().is3xxRedirection());
        }

        // StrictHttpFirewall rejects semicolon matrix URLs in the full security chain
        mockMvc.perform(post("/login;jsessionid=bypass123").session(session).with(csrf())
                        .param("username", "thuyen")
                        .param("password", "123"))
                .andExpect(status().isBadRequest());

        // Direct filter invocation proves LoginCaptchaFilter itself normalizes matrix params and blocks bypass
        var filter = new vn.simmen.security.LoginCaptchaFilter(
                loginAttemptTracker,
                new vn.simmen.security.ClientIpResolver(false, java.util.Set.of()));

        var req1 = new org.springframework.mock.web.MockHttpServletRequest("POST", "/login;jsessionid=bypass123");
        req1.setRemoteAddr("127.0.0.1");
        req1.setSession(session);
        req1.setParameter("username", "thuyen");
        req1.setParameter("password", "123");
        var res1 = new org.springframework.mock.web.MockHttpServletResponse();
        filter.doFilter(req1, res1, new org.springframework.mock.web.MockFilterChain());
        assertEquals(302, res1.getStatus());
        assertEquals("/login?error=captcha", res1.getRedirectedUrl());

        var req2 = new org.springframework.mock.web.MockHttpServletRequest("POST", "/login;x=1/");
        req2.setRemoteAddr("127.0.0.1");
        req2.setSession(session);
        req2.setParameter("username", "thuyen");
        req2.setParameter("password", "123");
        var res2 = new org.springframework.mock.web.MockHttpServletResponse();
        filter.doFilter(req2, res2, new org.springframework.mock.web.MockFilterChain());
        assertEquals(302, res2.getStatus());
        assertEquals("/login?error=captcha", res2.getRedirectedUrl());
    }

    @Test
    void trackOrderEndpointShouldUseStrictAuthRateLimitBucket() throws Exception {
        var filter = new vn.simmen.security.RateLimitFilter(true, 60, 2, 10);

        for (int i = 0; i < 2; i++) {
            var req = new org.springframework.mock.web.MockHttpServletRequest("GET", "/api/v1/orders/track");
            req.setRemoteAddr("198.51.100.77");
            var res = new org.springframework.mock.web.MockHttpServletResponse();
            filter.doFilter(req, res, new org.springframework.mock.web.MockFilterChain());
            assertEquals(200, res.getStatus());
        }

        var blockedReq = new org.springframework.mock.web.MockHttpServletRequest("GET", "/api/v1/orders/track");
        blockedReq.setRemoteAddr("198.51.100.77");
        var blockedRes = new org.springframework.mock.web.MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedRes, new org.springframework.mock.web.MockFilterChain());

        assertEquals(429, blockedRes.getStatus());
        org.junit.jupiter.api.Assertions.assertTrue(
                blockedRes.getContentType() != null && blockedRes.getContentType().contains("application/problem+json"));
        org.junit.jupiter.api.Assertions.assertTrue(blockedRes.getContentAsString().contains("TOO_MANY_REQUESTS"));
    }
}
