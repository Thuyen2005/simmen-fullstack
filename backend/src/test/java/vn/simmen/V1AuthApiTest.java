package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.entity.User;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.LoginAttemptTracker;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.PasswordResetService;
import vn.simmen.service.RegistrationOtpService;
import vn.simmen.service.TransactionalMailListener.TransactionalEmailEvent;

@SpringBootTest
@RecordApplicationEvents
class V1AuthApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private LoginAttemptTracker loginAttemptTracker;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordResetService passwordResetService;

    @Autowired
    private SessionRegistry sessionRegistry;

    @Autowired
    private RegistrationOtpService registrationOtpService;

    @Autowired
    private ApplicationEvents applicationEvents;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        loginAttemptTracker.clear();
        rateLimitFilter.clearCounters();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private String extractJsonString(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int idx = json.indexOf(marker);
        if (idx < 0) {
            return null;
        }
        int start = idx + marker.length();
        int end = json.indexOf('"', start);
        return end > start ? json.substring(start, end) : null;
    }

    @Test
    void csrfMeLoginPreserveCartAndLogoutShouldWorkEndToEnd() throws Exception {
        MockHttpSession session = new MockHttpSession();

        // 1. Fetch real CSRF token via /api/v1/auth/csrf
        MvcResult csrfRes = mockMvc.perform(get("/api/v1/auth/csrf").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.headerName").value("X-CSRF-TOKEN"))
                .andReturn();
        String csrfToken = extractJsonString(csrfRes.getResponse().getContentAsString(), "token");
        assertNotNull(csrfToken);

        // 2. Guest /me returns 200 authenticated=false
        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authenticated").value(false))
                .andExpect(jsonPath("$.data.user").value(nullValue()));

        // 3. Add guest item to cart before login
        mockMvc.perform(post("/api/cart/add").session(session)
                        .header("X-CSRF-TOKEN", csrfToken)
                        .param("productId", "1")
                        .param("size", "M")
                        .param("quantity", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1));

        // 4. POST /api/v1/auth/login without CSRF is rejected 403
        mockMvc.perform(post("/api/v1/auth/login").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"thuyen\",\"password\":\"123\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        // 5. Login with real CSRF token succeeds and preserves cart
        mockMvc.perform(post("/api/v1/auth/login").session(session)
                        .header("X-CSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"thuyen\",\"password\":\"123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.authenticated").value(true))
                .andExpect(jsonPath("$.data.user.username").value("thuyen"))
                .andExpect(jsonPath("$.data.user.roleName").value("USER"))
                .andExpect(jsonPath("$.data.cartItemCount").value(1))
                .andExpect(content().string(not(containsString("\"password\""))));

        // 6. Authenticated /me returns user info without password
        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authenticated").value(true))
                .andExpect(jsonPath("$.data.user.username").value("thuyen"))
                .andExpect(content().string(not(containsString("\"password\""))));

        // 7. Fetch fresh CSRF after session fixation rotation and logout
        MvcResult csrfAfterLogin = mockMvc.perform(get("/api/v1/auth/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();
        String freshCsrf = extractJsonString(csrfAfterLogin.getResponse().getContentAsString(), "token");
        assertNotNull(freshCsrf);

        mockMvc.perform(post("/api/v1/auth/logout").session(session)
                        .header("X-CSRF-TOKEN", freshCsrf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authenticated").value(false));
    }

    @Test
    void loginShouldEnforceCaptchaAfterThreeFailuresAndBlockLockedAccounts() throws Exception {
        MockHttpSession session = new MockHttpSession();

        // Locked account returns 403 ProblemDetail ACCOUNT_LOCKED
        mockMvc.perform(post("/api/v1/auth/login").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"khachkhoa\",\"password\":\"123\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.error").value("ACCOUNT_LOCKED"));

        // 3 bad attempts
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/v1/auth/login").session(session).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"thuyen\",\"password\":\"wrong\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("BAD_CREDENTIALS"))
                    .andExpect(jsonPath("$.captchaRequired").value(false));
        }

        mockMvc.perform(post("/api/v1/auth/login").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"thuyen\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("BAD_CREDENTIALS"))
                .andExpect(jsonPath("$.captchaRequired").value(true));

        // 4th attempt missing captcha -> 400 CAPTCHA_REQUIRED
        mockMvc.perform(post("/api/v1/auth/login").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"thuyen\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("CAPTCHA_REQUIRED"))
                .andExpect(jsonPath("$.captchaRequired").value(true));

        // 4th attempt wrong captcha -> 400 INVALID_CAPTCHA
        mockMvc.perform(post("/api/v1/auth/login").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"thuyen\",\"password\":\"123\",\"captcha\":\"BAD1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_CAPTCHA"));

        // Generate real captcha and log in
        mockMvc.perform(get("/captcha/image").session(session))
                .andExpect(status().isOk());
        String realCaptcha = (String) session.getAttribute("CAPTCHA_CODE");
        assertNotNull(realCaptcha);

        mockMvc.perform(post("/api/v1/auth/login").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"thuyen\",\"password\":\"123\",\"captcha\":\"" + realCaptcha + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authenticated").value(true));
    }

    @Test
    void registerValidationPasswordResetAndCorsShouldBehaveCorrectly() throws Exception {
        String testUser = "v1_auth_user";
        String testEmail = "v1_auth_user@simmen.vn";
        jdbcTemplate.update(
                "DELETE FROM PasswordResetTokens WHERE userId IN (SELECT userId FROM Users WHERE username = ?)",
                testUser);
        jdbcTemplate.update("DELETE FROM Users WHERE username = ?", testUser);

        try {
            // Invalid payload -> 400 ProblemDetail VALIDATION_ERROR with fieldErrors
            mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"\",\"username\":\"ab\",\"email\":\"bad\",\"password\":\"123\",\"confirmPassword\":\"123\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.fieldErrors.fullName").isNotEmpty())
                    .andExpect(jsonPath("$.fieldErrors.username").isNotEmpty())
                    .andExpect(jsonPath("$.fieldErrors.email").isNotEmpty());

            // Valid register -> 201 Created
            mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"V1 Test User\",\"username\":\"" + testUser + "\",\"email\":\"" + testEmail + "\",\"phone\":\"0901234567\",\"address\":\"Hue\",\"password\":\"Secret123\",\"confirmPassword\":\"Secret123\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.username").value(testUser));

            User saved = userRepository.findByUsername(testUser).orElse(null);
            assertNotNull(saved);
            assertTrue(saved.getPassword().startsWith("$2a$"));

            // Duplicate username -> 400 BAD_REQUEST ProblemDetail
            mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"Dup\",\"username\":\"" + testUser + "\",\"email\":\"other_v1@simmen.vn\",\"password\":\"Secret123\",\"confirmPassword\":\"Secret123\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

            // Forgot & reset password flow
            mockMvc.perform(post("/api/v1/auth/forgot-password").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"" + testEmail + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));

            mockMvc.perform(post("/api/v1/auth/reset-password").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"invalid-reset-token\",\"newPassword\":\"NewPass123\",\"confirmPassword\":\"NewPass123\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("INVALID_RESET_TOKEN"));

            Optional<String> rawTokenOpt = passwordResetService.requestPasswordReset(testEmail, "http://localhost:3000");
            assertTrue(rawTokenOpt.isPresent());
            mockMvc.perform(post("/api/v1/auth/reset-password").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"" + rawTokenOpt.get() + "\",\"newPassword\":\"NewPass123\",\"confirmPassword\":\"NewPass123\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));

            // New password works for login
            mockMvc.perform(post("/api/v1/auth/login").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + testUser + "\",\"password\":\"NewPass123\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.user.username").value(testUser));

            // CORS preflight checks
            mockMvc.perform(options("/api/v1/auth/me")
                            .header("Origin", "http://localhost:3000")
                            .header("Access-Control-Request-Method", "GET"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                    .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

            MvcResult evilCors = mockMvc.perform(options("/api/v1/auth/me")
                            .header("Origin", "https://evil.example.com")
                            .header("Access-Control-Request-Method", "GET"))
                    .andReturn();
            assertEquals(null, evilCors.getResponse().getHeader("Access-Control-Allow-Origin"));
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM PasswordResetTokens WHERE userId IN (SELECT userId FROM Users WHERE username = ?)",
                    testUser);
            jdbcTemplate.update("DELETE FROM Users WHERE username = ?", testUser);
        }
    }

    @Test
    void expiredAndLockedApiSessionsShouldReturn401ProblemDetailInsteadOfRedirect() throws Exception {
        User activeUser = userRepository.findByUsername("thuyen")
                .orElseThrow(() -> new IllegalStateException("Seed user 'thuyen' missing"));
        MockHttpSession expiredSession = new MockHttpSession();
        sessionRegistry.registerNewSession(expiredSession.getId(), new SimmenUserDetails(activeUser));
        sessionRegistry.getSessionInformation(expiredSession.getId()).expireNow();

        try {
            mockMvc.perform(get("/api/v1/account/profile").session(expiredSession))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.error").value("SESSION_EXPIRED"));
        } finally {
            sessionRegistry.removeSessionInformation(expiredSession.getId());
        }

        User lockedUser = userRepository.findByUsername("khachkhoa")
                .orElseThrow(() -> new IllegalStateException("Seed user 'khachkhoa' missing"));
        MockHttpSession lockedSession = new MockHttpSession();
        sessionRegistry.registerNewSession(lockedSession.getId(), new SimmenUserDetails(lockedUser));
        sessionRegistry.getSessionInformation(lockedSession.getId()).expireNow();

        try {
            mockMvc.perform(get("/api/v1/account/profile").session(lockedSession))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.error").value("ACCOUNT_LOCKED"));
        } finally {
            sessionRegistry.removeSessionInformation(lockedSession.getId());
        }
    }

    @Test
    void registerEmailOtpFlowShouldEnforceCooldownAttemptsAndPreventBypass() throws Exception {
        String otpUser = "v1_otp_user";
        String otpEmail = "v1_otp_user@simmen.vn";
        jdbcTemplate.update("DELETE FROM Users WHERE username = ? OR email = ?", otpUser, otpEmail);

        boolean originalRequired = registrationOtpService.isOtpRequired();
        registrationOtpService.setOtpRequired(true);

        try {
            // Existing username is rejected cleanly before issuing an OTP email
            mockMvc.perform(post("/api/v1/auth/register/send-otp").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"Dup\",\"username\":\"thuyen\",\"email\":\"" + otpEmail + "\",\"password\":\"Secret123\",\"confirmPassword\":\"Secret123\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

            // Direct registration without OTP is blocked when OTP enforcement is active
            mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"OTP Test User\",\"username\":\"" + otpUser + "\",\"email\":\"" + otpEmail + "\",\"phone\":\"0901234567\",\"address\":\"Hue\",\"password\":\"Secret123\",\"confirmPassword\":\"Secret123\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("OTP_REQUIRED"));

            // Send OTP succeeds and dispatches a 6-digit HTML email challenge
            mockMvc.perform(post("/api/v1/auth/register/send-otp").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"OTP Test User\",\"username\":\"" + otpUser + "\",\"email\":\"" + otpEmail + "\",\"phone\":\"0901234567\",\"address\":\"Hue\",\"password\":\"Secret123\",\"confirmPassword\":\"Secret123\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.expiresInSeconds").value(600))
                    .andExpect(jsonPath("$.data.resendCooldownSeconds").value(60))
                    .andExpect(jsonPath("$.data.otpRequired").value(true));

            TransactionalEmailEvent mailEvent = applicationEvents.stream(TransactionalEmailEvent.class)
                    .filter(ev -> otpEmail.equalsIgnoreCase(ev.toEmail()))
                    .reduce((first, second) -> second)
                    .orElse(null);
            assertNotNull(mailEvent);

            Matcher matcher = Pattern.compile("(\\d{6})").matcher(mailEvent.subject());
            assertTrue(matcher.find());
            String issuedOtp = matcher.group(1);
            String renderedHtml = mailEvent.resolveHtmlBody();
            assertTrue(renderedHtml.contains(issuedOtp));
            assertTrue(renderedHtml.contains("10 phút"));

            // Immediate resend triggers 429 cooldown
            mockMvc.perform(post("/api/v1/auth/register/send-otp").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"OTP Test User\",\"username\":\"" + otpUser + "\",\"email\":\"" + otpEmail + "\",\"phone\":\"0901234567\",\"address\":\"Hue\",\"password\":\"Secret123\",\"confirmPassword\":\"Secret123\"}"))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(jsonPath("$.error").value("OTP_COOLDOWN"))
                    .andExpect(jsonPath("$.retryAfterSeconds").isNumber());

            // Wrong OTP is rejected
            String wrongOtp = "000000".equals(issuedOtp) ? "999999" : "000000";
            mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"OTP Test User\",\"username\":\"" + otpUser + "\",\"email\":\"" + otpEmail + "\",\"phone\":\"0901234567\",\"address\":\"Hue\",\"password\":\"Secret123\",\"confirmPassword\":\"Secret123\",\"otp\":\"" + wrongOtp + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

            // Valid 6-digit OTP creates the user account cleanly
            mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"OTP Test User\",\"username\":\"" + otpUser + "\",\"email\":\"" + otpEmail + "\",\"phone\":\"0901234567\",\"address\":\"Hue\",\"password\":\"Secret123\",\"confirmPassword\":\"Secret123\",\"otp\":\"" + issuedOtp + "\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.username").value(otpUser));

            assertTrue(userRepository.findByUsername(otpUser).isPresent());
        } finally {
            registrationOtpService.setOtpRequired(originalRequired);
            jdbcTemplate.update("DELETE FROM Users WHERE username = ? OR email = ?", otpUser, otpEmail);
        }
    }
}
