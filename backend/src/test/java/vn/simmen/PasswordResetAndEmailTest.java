package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.concurrent.Executor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.config.AsyncConfig;
import vn.simmen.entity.Order;
import vn.simmen.entity.User;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.service.EmailService;
import vn.simmen.service.MailDispatchTask;
import vn.simmen.service.PasswordResetService;
import vn.simmen.service.TransactionalMailListener;

@SpringBootTest
class PasswordResetAndEmailTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetService passwordResetService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private AsyncConfig asyncConfig;

    @Autowired
    private MailDispatchTask mailDispatchTask;

    @Autowired
    @Qualifier("mailTaskExecutor")
    private Executor mailTaskExecutor;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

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

    @Test
    void forgotPasswordAntiEnumerationSha256AndSingleUseResetShouldWork() throws Exception {
        Integer flywayV5 = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.flyway_schema_history WHERE version = '5' AND success = 1",
                Integer.class);
        assertEquals(1, flywayV5);

        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        String originalPassword = thuyen.getPassword();
        String email = thuyen.getEmail();

        try {
            // 1. Login page links to /forgot-password & unknown email returns generic confirmation (anti-enumeration)
            mockMvc.perform(get("/login"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("/forgot-password")));

            mockMvc.perform(post("/forgot-password").with(csrf())
                    .param("email", "unknown.user.simmen@example.com"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Nếu email tồn tại")));

            // 2. Request real reset token -> stored as SHA-256 hex digest (not raw token)
            Optional<String> rawOpt = passwordResetService.requestPasswordReset(email, "http://localhost:8081");
            assertTrue(rawOpt.isPresent());
            String rawToken = rawOpt.get();
            String expectedHash = PasswordResetService.sha256Hex(rawToken);
            assertNotEquals(rawToken, expectedHash);
            assertEquals(64, expectedHash.length());

            Integer hashCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM dbo.PasswordResetTokens WHERE userId = ? AND tokenHash = ? AND usedAt IS NULL",
                    Integer.class, thuyen.getUserId(), expectedHash);
            assertEquals(1, hashCount);

            // 2b. Establish an active authenticated session before reset
            MockHttpSession activeSession = new MockHttpSession();
            mockMvc.perform(post("/login").session(activeSession).with(csrf())
                    .param("username", "thuyen")
                    .param("password", "123"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/orders").session(activeSession))
                    .andExpect(status().isOk());

            // 3. Reject password > 64 chars & > 72 UTF-8 bytes, then reset cleanly and expire active session
            String over64 = "A".repeat(80);
            assertFalse(passwordResetService.resetPassword(rawToken, over64));
            mockMvc.perform(post("/reset-password").with(csrf())
                    .param("token", rawToken)
                    .param("newPassword", over64)
                    .param("confirmPassword", over64))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Mật khẩu mới phải từ 6 đến 64 ký tự.")));

            String over72Utf8 = "ế".repeat(30);
            assertFalse(passwordResetService.resetPassword(rawToken, over72Utf8));
            mockMvc.perform(post("/reset-password").with(csrf())
                    .param("token", rawToken)
                    .param("newPassword", over72Utf8)
                    .param("confirmPassword", over72Utf8))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("72 byte UTF-8")));

            mockMvc.perform(get("/forgot-password"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("sm-storefront-body")));

            mockMvc.perform(get("/reset-password").param("token", rawToken))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("sm-storefront-body")))
                    .andExpect(content().string(containsString("Mật khẩu mới")));

            mockMvc.perform(post("/reset-password").with(csrf())
                    .param("token", rawToken)
                    .param("newPassword", "NewSimmen2026!")
                    .param("confirmPassword", "NewSimmen2026!"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?msg=password_reset"));

            // Prior active session must be expired immediately after reset
            mockMvc.perform(get("/orders").session(activeSession))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error=session_expired"));

            // 4. Token cannot be reused; locked account skips reset request; user can sign in with new password
            assertFalse(passwordResetService.isTokenValid(rawToken));
            assertFalse(passwordResetService.resetPassword(rawToken, "AnotherPass99"));

            User hoangnam = userRepository.findByUsername("hoangnam").orElseThrow();
            try {
                jdbcTemplate.update("UPDATE dbo.Users SET active = 0 WHERE userId = ?", hoangnam.getUserId());
                assertTrue(passwordResetService.requestPasswordReset(hoangnam.getEmail(), "http://localhost:8081").isEmpty());
            } finally {
                jdbcTemplate.update("UPDATE dbo.Users SET active = 1 WHERE userId = ?", hoangnam.getUserId());
            }

            rateLimitFilter.clearCounters();
            mockMvc.perform(post("/login").with(csrf())
                    .param("username", "thuyen")
                    .param("password", "NewSimmen2026!"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/home?msg=login_success"));
        } finally {
            jdbcTemplate.update("DELETE FROM dbo.PasswordResetTokens WHERE userId = ?", thuyen.getUserId());
            jdbcTemplate.update("UPDATE dbo.Users SET password = ? WHERE userId = ?", originalPassword, thuyen.getUserId());
        }
    }

    @Test
    void transactionalEmailTemplatesShouldRenderCleanly() {
        User user = userRepository.findByUsername("thuyen").orElseThrow();

        Order sample = new Order();
        sample.setOrderId(999);
        sample.setUser(user);
        sample.setReceiverName("Hoàng Thuyên");
        sample.setReceiverPhone("0349901691");
        sample.setShippingAddress("120 Nguyễn Huệ, TP. Huế");
        sample.setPaymentMethod("VIETQR");
        sample.setPaymentStatus(Order.PAYMENT_PAID);
        sample.setStatus(Order.STATUS_SHIPPING);
        sample.setTotalAmount(798_000L);

        String confirmHtml = emailService.renderOrderConfirmationHtml(sample);
        assertTrue(confirmHtml.contains("#999"));
        assertTrue(confirmHtml.contains("798.000đ"));
        assertTrue(confirmHtml.contains("VIETQR"));
        assertTrue(confirmHtml.contains("/account/orders/999"));

        String statusHtml = emailService.renderOrderStatusHtml(sample);
        assertTrue(statusHtml.contains("#999"));
        assertTrue(statusHtml.contains("Đang giao"));
        assertTrue(statusHtml.contains("/account/orders/999"));

        String resetHtml = emailService.renderPasswordResetHtml(user, "http://localhost:8081/reset-password?token=abc");
        assertTrue(resetHtml.contains("http://localhost:8081/reset-password?token=abc"));
        assertTrue(resetHtml.contains("15 phút"));

        String paymentHtml = emailService.renderPaymentReceivedHtml(sample, "SEPAY-FT2634800099");
        assertTrue(paymentHtml.contains("#999"));
        assertTrue(paymentHtml.contains("SEPAY-FT2634800099"));
        assertTrue(paymentHtml.contains("798.000đ"));
        assertTrue(paymentHtml.contains("VIETQR"));
        assertTrue(paymentHtml.contains("/account/orders/999"));

        String escapedPaymentHtml = emailService.renderPaymentReceivedHtml(sample, "<script>alert(1)</script>");
        assertFalse(escapedPaymentHtml.contains("<script>"));
        assertTrue(escapedPaymentHtml.contains("&lt;script&gt;"));

        // Safe no-op guards when order, user, or email is missing
        emailService.sendPaymentReceived(null, "REF");
        Order noUserOrder = new Order();
        noUserOrder.setOrderId(1000);
        emailService.sendPaymentReceived(noUserOrder, "REF");
        User blankEmailUser = new User();
        blankEmailUser.setEmail("   ");
        noUserOrder.setUser(blankEmailUser);
        emailService.sendPaymentReceived(noUserOrder, "REF");
    }

    @Test
    void asyncMailExecutorAndAfterCommitListenerShouldSkipRollbackAndRunOnCommit() throws Exception {
        assertTrue(mailTaskExecutor instanceof ThreadPoolTaskExecutor);
        ThreadPoolTaskExecutor pool = (ThreadPoolTaskExecutor) mailTaskExecutor;
        assertEquals(2, pool.getCorePoolSize());
        assertEquals(6, pool.getMaxPoolSize());
        assertEquals("simmen-mail-", pool.getThreadNamePrefix());
        assertTrue(asyncConfig.getAsyncUncaughtExceptionHandler() != null);

        TransactionalEventListener listenerMeta = TransactionalMailListener.class
                .getMethod("onTransactionalEmail", TransactionalMailListener.TransactionalEmailEvent.class)
                .getAnnotation(TransactionalEventListener.class);
        assertEquals(TransactionPhase.AFTER_COMMIT, listenerMeta.phase());

        User user = userRepository.findByUsername("thuyen").orElseThrow();
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        long deadline = System.currentTimeMillis() + 1000L;
        while ((pool.getActiveCount() > 0 || pool.getQueueSize() > 0) && System.currentTimeMillis() < deadline) {
            Thread.sleep(10L);
        }
        long completedBefore = pool.getThreadPoolExecutor().getCompletedTaskCount();

        txTemplate.executeWithoutResult(status -> {
            emailService.sendPasswordReset(user, "http://localhost:8080/reset-password?token=rollback");
            status.setRollbackOnly();
        });
        Thread.sleep(40L);
        assertEquals(completedBefore, pool.getThreadPoolExecutor().getCompletedTaskCount());

        txTemplate.executeWithoutResult(status ->
                emailService.sendPasswordReset(user, "http://localhost:8080/reset-password?token=commit"));
        long commitDeadline = System.currentTimeMillis() + 1500L;
        while (pool.getThreadPoolExecutor().getCompletedTaskCount() < completedBefore + 1
                && System.currentTimeMillis() < commitDeadline) {
            Thread.sleep(10L);
        }
        assertTrue(pool.getThreadPoolExecutor().getCompletedTaskCount() >= completedBefore + 1);
    }

    @Test
    void asyncMailTaskShouldHandleDisabledFlagAndUncaughtExceptionHandlerSafely() throws Exception {
        mailDispatchTask.sendHtmlAsync("thuyen@gmail.com", "Disabled Test", "<p>Body</p>");
        mailDispatchTask.sendHtmlAsync("   ", "Blank Email", "<p>Body</p>");
        mailDispatchTask.sendHtmlAsync(null, null, null);

        var method = MailDispatchTask.class.getMethod("sendHtmlAsync", String.class, String.class, String.class);
        asyncConfig.getAsyncUncaughtExceptionHandler().handleUncaughtException(
                new IllegalStateException("Simulated SMTP error"), method, "thuyen@gmail.com", "Test", "<p/>");
        assertTrue(method != null);
    }

    @Test
    void templateRenderingFailureInTransactionalEventShouldNotRollbackBusinessTransaction() {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        String origAddress = thuyen.getAddress();
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        try {
            txTemplate.executeWithoutResult(status -> {
                jdbcTemplate.update("UPDATE dbo.Users SET address = ? WHERE userId = ?",
                        "After-Commit Mail Safe Address", thuyen.getUserId());
                eventPublisher.publishEvent(new TransactionalMailListener.TransactionalEmailEvent(
                        "thuyen@simmen.vn",
                        "Template Failure Test",
                        null,
                        () -> {
                            throw new IllegalStateException("Simulated Thymeleaf failure after commit");
                        }));
            });
            assertEquals("After-Commit Mail Safe Address",
                    userRepository.findById(thuyen.getUserId()).orElseThrow().getAddress());
        } finally {
            jdbcTemplate.update("UPDATE dbo.Users SET address = ? WHERE userId = ?", origAddress, thuyen.getUserId());
        }
    }
}
