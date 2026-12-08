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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.entity.User;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.LoginAttemptTracker;
import vn.simmen.security.RateLimitFilter;

@SpringBootTest
class AuthModuleTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private LoginAttemptTracker loginAttemptTracker;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        loginAttemptTracker.clear();
        rateLimitFilter.clearCounters();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void seedUsersShouldRespectRolesAndLockedAccount() throws Exception {
        // Admin login
        mockMvc.perform(post("/login").with(csrf())
                .param("username", "admin")
                .param("password", "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home?msg=login_success"));

        // Customer login & access denied on /admin/**
        MvcResult custLogin = mockMvc.perform(post("/login").with(csrf())
                .param("username", "thuyen")
                .param("password", "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home?msg=login_success"))
                .andReturn();

        MockHttpSession custSession = (MockHttpSession) custLogin.getRequest().getSession(false);
        mockMvc.perform(get("/admin/dashboard").session(custSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home?error=access_denied"));

        // Locked account login
        mockMvc.perform(post("/login").with(csrf())
                .param("username", "khachkhoa")
                .param("password", "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=locked"));
    }

    @Test
    void loginShouldRequireCaptchaAfterThreeFailures() throws Exception {
        MockHttpSession session = new MockHttpSession();

        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/login").session(session).with(csrf())
                    .param("username", "thuyen")
                    .param("password", "wrongpass"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error=bad_credentials"));
        }

        // 4th attempt without valid captcha must fail with captcha error
        mockMvc.perform(post("/login").session(session).with(csrf())
                .param("username", "thuyen")
                .param("password", "123")
                .param("captcha", "WRONG"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=captcha"));

        // Fetch generated captcha image and log in with real CAPTCHA_CODE
        mockMvc.perform(get("/captcha/image").session(session))
                .andExpect(status().isOk());
        String realCode = (String) session.getAttribute("CAPTCHA_CODE");
        assertNotNull(realCode);

        mockMvc.perform(post("/login").session(session).with(csrf())
                .param("username", "thuyen")
                .param("password", "123")
                .param("captcha", realCode))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home?msg=login_success"));
    }

    @Test
    void registerShouldHashWithBCryptAndProfileShouldUpdateAndCleanUp() throws Exception {
        String testUsername = "auth_test_u1";
        jdbcTemplate.update("DELETE FROM Users WHERE username = ?", testUsername);

        try {
            mockMvc.perform(post("/register").with(csrf())
                    .param("fullName", "Auth Test User")
                    .param("username", testUsername)
                    .param("email", "auth_test_u1@simmen.vn")
                    .param("phone", "0901112233")
                    .param("address", "Hue")
                    .param("password", "123456")
                    .param("confirmPassword", "123456"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?msg=registered"));

            User saved = userRepository.findByUsername(testUsername).orElse(null);
            assertNotNull(saved);
            assertTrue(saved.getPassword().startsWith("$2a$"), "Password must be BCrypt hashed");
            assertEquals(0, saved.getRole());

            // Duplicate username check
            mockMvc.perform(post("/register").with(csrf())
                    .param("fullName", "Dup User")
                    .param("username", testUsername)
                    .param("email", "other@simmen.vn")
                    .param("password", "123456")
                    .param("confirmPassword", "123456"))
                    .andExpect(status().isOk());

            // Login with BCrypt user
            MvcResult loginRes = mockMvc.perform(post("/login").with(csrf())
                    .param("username", testUsername)
                    .param("password", "123456"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/home?msg=login_success"))
                    .andReturn();
            MockHttpSession userSession = (MockHttpSession) loginRes.getRequest().getSession(false);

            // Update profile
            mockMvc.perform(post("/profile/info").session(userSession).with(csrf())
                    .param("fullName", "Auth Test Updated")
                    .param("email", "auth_test_u1@simmen.vn")
                    .param("phone", "0909998887")
                    .param("address", "Da Nang"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/profile"));

            User updated = userRepository.findByUsername(testUsername).orElseThrow();
            assertEquals("Auth Test Updated", updated.getFullName());
            assertEquals("Da Nang", updated.getAddress());

            // Change password
            mockMvc.perform(post("/profile/password").session(userSession).with(csrf())
                    .param("oldPassword", "123456")
                    .param("newPassword", "654321")
                    .param("confirmPassword", "654321"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/profile"));

            // Login with new password
            mockMvc.perform(post("/login").with(csrf())
                    .param("username", testUsername)
                    .param("password", "654321"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/home?msg=login_success"));
        } finally {
            jdbcTemplate.update("DELETE FROM Users WHERE username = ?", testUsername);
        }
    }

    @Test
    void validationShouldRejectWeakPasswordAndInvalidPhoneFormat() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Weak Pass User")
                        .param("username", "weakpass_user99")
                        .param("email", "weakpass99@simmen.vn")
                        .param("phone", "12345abc")
                        .param("password", "12345")
                        .param("confirmPassword", "12345"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("6 ký tự")))
                .andExpect(content().string(containsString("Số điện thoại")));
        assertFalse(userRepository.findByUsername("weakpass_user99").isPresent());

        MvcResult loginRes = mockMvc.perform(post("/login").with(csrf())
                        .param("username", "thuyen")
                        .param("password", "123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginRes.getRequest().getSession(false);

        mockMvc.perform(post("/profile/info").session(session).with(csrf())
                        .param("fullName", "Hoàng Thuyên")
                        .param("email", "thuyen@simmen.vn")
                        .param("phone", "invalid-phone"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Số điện thoại")));

        mockMvc.perform(post("/profile/password").session(session).with(csrf())
                        .param("oldPassword", "123")
                        .param("newPassword", "12345")
                        .param("confirmPassword", "12345"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("6 ký tự")));
    }

    @Test
    void bcrypt72ByteLimitAndChangePasswordOtherSessionExpiryShouldHold() throws Exception {
        String testUsername = "auth_bcrypt72_u";
        jdbcTemplate.update("DELETE FROM Users WHERE username = ?", testUsername);
        String over72Utf8 = "ế".repeat(30); // 30 chars <= 64, 90 UTF-8 bytes > 72

        try {
            // 1. Register rejects >72 UTF-8 byte multi-byte password cleanly
            mockMvc.perform(post("/register").with(csrf())
                    .param("fullName", "Bcrypt Limit User")
                    .param("username", testUsername)
                    .param("email", "bcrypt72@simmen.vn")
                    .param("phone", "0901234567")
                    .param("address", "Hue")
                    .param("password", over72Utf8)
                    .param("confirmPassword", over72Utf8))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("72 byte UTF-8")));
            assertFalse(userRepository.findByUsername(testUsername).isPresent());

            // Register valid user
            mockMvc.perform(post("/register").with(csrf())
                    .param("fullName", "Bcrypt Limit User")
                    .param("username", testUsername)
                    .param("email", "bcrypt72@simmen.vn")
                    .param("phone", "0901234567")
                    .param("address", "Hue")
                    .param("password", "Pass123!")
                    .param("confirmPassword", "Pass123!"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?msg=registered"));

            // 2. Login with >72 byte password fails cleanly without throwing IllegalArgumentException
            mockMvc.perform(post("/login").with(csrf())
                    .param("username", testUsername)
                    .param("password", "A".repeat(100)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error=bad_credentials"));

            // 3. Log in two separate sessions for the same user
            MvcResult resPrimary = mockMvc.perform(post("/login").with(csrf())
                    .param("username", testUsername)
                    .param("password", "Pass123!"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            MockHttpSession primarySession = (MockHttpSession) resPrimary.getRequest().getSession(false);

            MvcResult resOther = mockMvc.perform(post("/login").with(csrf())
                    .param("username", testUsername)
                    .param("password", "Pass123!"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            MockHttpSession otherSession = (MockHttpSession) resOther.getRequest().getSession(false);

            // 4. Reject >72 UTF-8 byte password change safely
            mockMvc.perform(post("/profile/password").session(primarySession).with(csrf())
                    .param("oldPassword", "Pass123!")
                    .param("newPassword", over72Utf8)
                    .param("confirmPassword", over72Utf8))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/profile"))
                    .andExpect(flash().attribute("errorPass", containsString("72 byte UTF-8")));

            // 5. Valid password change keeps current session active and expires the other session
            mockMvc.perform(post("/profile/password").session(primarySession).with(csrf())
                    .param("oldPassword", "Pass123!")
                    .param("newPassword", "NewPass456!")
                    .param("confirmPassword", "NewPass456!"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/profile"))
                    .andExpect(flash().attribute("successPass", containsString("Đổi mật khẩu thành công")));

            mockMvc.perform(get("/profile").session(primarySession))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("bcrypt72@simmen.vn")));

            mockMvc.perform(get("/orders").session(otherSession))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error=session_expired"));

            mockMvc.perform(get("/login").param("error", "session_expired"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Phiên đăng nhập đã hết hạn")));
        } finally {
            jdbcTemplate.update("DELETE FROM Users WHERE username = ?", testUsername);
        }
    }

    @Test
    void cookieRotationShouldNotBypassLoginCaptchaAndSuccessClearsAttempts() throws Exception {
        // 1. Fail 3 times using brand-new sessions (simulating JSESSIONID cookie rotation)
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/login").with(csrf())
                    .param("username", "thuyen")
                    .param("password", "wrongpass-" + i))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error=bad_credentials"));
        }

        // 2. 4th attempt with yet another fresh session and valid password without captcha is STILL blocked
        MockHttpSession rotatedSession = new MockHttpSession();
        mockMvc.perform(post("/login").session(rotatedSession).with(csrf())
                .param("username", "thuyen")
                .param("password", "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=captcha"));
        assertTrue(rotatedSession.getAttribute("loginFailCount") instanceof Integer cnt && cnt >= 3);

        // 3. Solving captcha succeeds and resets tracked failure counter
        mockMvc.perform(get("/captcha/image").session(rotatedSession))
                .andExpect(status().isOk());
        String realCode = (String) rotatedSession.getAttribute("CAPTCHA_CODE");
        assertNotNull(realCode);

        mockMvc.perform(post("/login").session(rotatedSession).with(csrf())
                .param("username", "thuyen")
                .param("password", "123")
                .param("captcha", realCode))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home?msg=login_success"));

        mockMvc.perform(post("/login").with(csrf())
                .param("username", "thuyen")
                .param("password", "wrong-after-reset"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=bad_credentials"));
    }

    @Test
    void profileUpdateDuplicateEmailAndWrongOldPasswordShouldShowClearErrors() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        User admin = userRepository.findByUsername("admin").orElseThrow();

        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").session(session).with(csrf())
                        .param("username", "thuyen")
                        .param("password", "123"))
                .andExpect(status().is3xxRedirection());

        // Duplicate email belonging to admin -> rejected gracefully via errorInfo flash
        mockMvc.perform(post("/profile/info").session(session).with(csrf())
                        .param("fullName", thuyen.getFullName())
                        .param("email", admin.getEmail())
                        .param("phone", "0901234567")
                        .param("address", "TP. Huế"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("errorInfo", containsString("đã được sử dụng")));

        // Wrong oldPassword -> rejected gracefully via errorPass flash
        mockMvc.perform(post("/profile/password").session(session).with(csrf())
                        .param("oldPassword", "wrong-old-pass")
                        .param("newPassword", "ValidPass123!")
                        .param("confirmPassword", "ValidPass123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("errorPass", containsString("không chính xác")));
    }

    @Test
    void loginAttemptTrackerEvictionShouldPreserveRecentCounters() {
        LoginAttemptTracker tracker = new LoginAttemptTracker(20);
        for (int f = 0; f < 3; f++) {
            tracker.recordFailure("oldest_user", "10.0.0.1");
        }
        for (int i = 1; i <= 19; i++) {
            for (int f = 0; f < 3; f++) {
                tracker.recordFailure("user_" + i, "10.0.0." + (i + 1));
            }
        }
        // Trigger capacity eviction (~10% oldest = 2 entries) instead of full map clear
        tracker.recordFailure("overflow_user", "10.0.0.99");

        assertEquals(0, tracker.getFailureCount("oldest_user", "10.0.0.1"));
        assertTrue(tracker.requiresCaptcha(null, "user_19", "10.0.0.20"));
        assertTrue(tracker.requiresCaptcha(null, "user_10", "10.0.0.11"));
    }
}
