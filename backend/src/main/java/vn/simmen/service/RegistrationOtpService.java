package vn.simmen.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Issues and verifies salted 6-digit email OTP challenges before customer registration.
 */
@Service
public class RegistrationOtpService {

    public static final int OTP_TTL_SECONDS = 600;
    public static final int RESEND_COOLDOWN_SECONDS = 60;
    public static final int MAX_VERIFY_ATTEMPTS = 5;
    private static final int MAX_ENTRIES = 10_000;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public record OtpDispatchResult(String maskedEmail, int expiresInSeconds, int resendCooldownSeconds) {}

    public static class OtpCooldownException extends RuntimeException {
        private final long retryAfterSeconds;

        public OtpCooldownException(String message, long retryAfterSeconds) {
            super(message);
            this.retryAfterSeconds = retryAfterSeconds;
        }

        public long getRetryAfterSeconds() {
            return retryAfterSeconds;
        }
    }

    public static class OtpRequiredException extends RuntimeException {
        public OtpRequiredException(String message) {
            super(message);
        }
    }

    private static final class OtpEntry {
        private final byte[] salt;
        private final byte[] expectedHash;
        private final long sentAtMillis;
        private final long expiresAtMillis;
        private final long sequenceOrder;
        private final AtomicInteger failedAttempts = new AtomicInteger(0);

        private OtpEntry(byte[] salt, byte[] expectedHash, long sentAtMillis, long expiresAtMillis, long sequenceOrder) {
            this.salt = salt;
            this.expectedHash = expectedHash;
            this.sentAtMillis = sentAtMillis;
            this.expiresAtMillis = expiresAtMillis;
            this.sequenceOrder = sequenceOrder;
        }
    }

    private final EmailService emailService;
    private volatile boolean otpRequired;
    private final AtomicLong sequence = new AtomicLong(0L);
    private final Map<String, OtpEntry> challenges = new ConcurrentHashMap<>();

    @Autowired
    public RegistrationOtpService(
            EmailService emailService,
            @Value("${simmen.auth.register-otp-required:false}") boolean otpRequired) {
        this.emailService = emailService;
        this.otpRequired = otpRequired;
    }

    public boolean isOtpRequired() {
        return otpRequired;
    }

    public void setOtpRequired(boolean otpRequired) {
        this.otpRequired = otpRequired;
    }

    public OtpDispatchResult issueOtp(String rawEmail, String fullName) {
        String cleanEmail = normalizeEmail(rawEmail);
        if (cleanEmail.isEmpty()) {
            throw new IllegalArgumentException("Email không được để trống.");
        }

        long now = System.currentTimeMillis();
        evictExpiredOrOverflow(now);

        OtpEntry existing = challenges.get(cleanEmail);
        if (existing != null && existing.expiresAtMillis > now) {
            long elapsedMillis = now - existing.sentAtMillis;
            long cooldownMillis = RESEND_COOLDOWN_SECONDS * 1000L;
            if (elapsedMillis < cooldownMillis) {
                long retryAfter = Math.max(1L, (cooldownMillis - elapsedMillis + 999L) / 1000L);
                throw new OtpCooldownException(
                        "Vui lòng đợi " + retryAfter + " giây trước khi yêu cầu gửi lại mã xác thực.",
                        retryAfter);
            }
        }

        String otpCode = String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000));
        byte[] salt = new byte[16];
        SECURE_RANDOM.nextBytes(salt);
        byte[] expectedHash = hashOtp(salt, cleanEmail, otpCode);

        OtpEntry next = new OtpEntry(
                salt,
                expectedHash,
                now,
                now + OTP_TTL_SECONDS * 1000L,
                sequence.incrementAndGet());
        challenges.put(cleanEmail, next);

        emailService.sendRegistrationOtp(rawEmail.trim(), fullName, otpCode, OTP_TTL_SECONDS / 60);
        return new OtpDispatchResult(maskEmail(cleanEmail), OTP_TTL_SECONDS, RESEND_COOLDOWN_SECONDS);
    }

    public void verifyAndConsumeOtp(String rawEmail, String rawOtp) {
        if (rawOtp == null || rawOtp.isBlank()) {
            throw new OtpRequiredException("Vui lòng xác thực mã OTP đã gửi qua email trước khi tạo tài khoản.");
        }
        String trimmedOtp = rawOtp.trim();
        if (!trimmedOtp.matches("^\\d{6}$")) {
            throw new IllegalArgumentException("Mã xác thực phải gồm đúng 6 chữ số.");
        }

        String cleanEmail = normalizeEmail(rawEmail);
        OtpEntry entry = challenges.get(cleanEmail);
        long now = System.currentTimeMillis();
        if (entry == null || now >= entry.expiresAtMillis) {
            if (entry != null) {
                challenges.remove(cleanEmail, entry);
            }
            throw new IllegalArgumentException(
                    "Mã xác thực không tồn tại hoặc đã hết hạn (10 phút). Vui lòng bấm gửi lại mã mới.");
        }

        byte[] candidateHash = hashOtp(entry.salt, cleanEmail, trimmedOtp);
        if (!MessageDigest.isEqual(entry.expectedHash, candidateHash)) {
            int attempts = entry.failedAttempts.incrementAndGet();
            if (attempts >= MAX_VERIFY_ATTEMPTS) {
                challenges.remove(cleanEmail, entry);
                throw new IllegalArgumentException(
                        "Bạn đã nhập sai mã xác thực quá 5 lần. Vui lòng yêu cầu gửi lại mã mới.");
            }
            throw new IllegalArgumentException(
                    "Mã xác thực không chính xác. Bạn còn " + (MAX_VERIFY_ATTEMPTS - attempts) + " lần thử.");
        }

        if (!challenges.remove(cleanEmail, entry)) {
            throw new IllegalArgumentException(
                    "Mã xác thực không tồn tại hoặc đã được sử dụng. Vui lòng yêu cầu mã mới.");
        }
    }

    private void evictExpiredOrOverflow(long now) {
        challenges.entrySet().removeIf(e -> e.getValue().expiresAtMillis <= now);
        if (challenges.size() >= MAX_ENTRIES) {
            challenges.entrySet().stream()
                    .min(Comparator.comparingLong(e -> e.getValue().sequenceOrder))
                    .map(Map.Entry::getKey)
                    .ifPresent(challenges::remove);
        }
    }

    private static byte[] hashOtp(byte[] salt, String normalizedEmail, String otpCode) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            md.update((":" + normalizedEmail + ":" + otpCode).getBytes(StandardCharsets.UTF_8));
            return md.digest();
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot hash registration OTP", ex);
        }
    }

    private static String normalizeEmail(String rawEmail) {
        return rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
    }

    static String maskEmail(String normalizedEmail) {
        int atIdx = normalizedEmail.indexOf('@');
        if (atIdx <= 1) {
            return normalizedEmail;
        }
        String local = normalizedEmail.substring(0, atIdx);
        String domain = normalizedEmail.substring(atIdx);
        int visible = Math.min(2, local.length());
        return local.substring(0, visible) + "***" + domain;
    }
}
