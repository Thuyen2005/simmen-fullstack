package vn.simmen.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.entity.PasswordResetToken;
import vn.simmen.entity.User;
import vn.simmen.repository.PasswordResetTokenRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.SmartBCryptPasswordEncoder;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    public static final int TOKEN_TTL_MINUTES = 15;
    public static final int MAX_PASSWORD_LENGTH = 64;
    public static final int MAX_EMAIL_LENGTH = 100;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final UserService userService;

    public PasswordResetService(UserRepository userRepository,
                                PasswordResetTokenRepository tokenRepository,
                                PasswordEncoder passwordEncoder,
                                EmailService emailService,
                                UserService userService) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.userService = userService;
    }

    @Transactional(rollbackFor = Exception.class)
    public Optional<String> requestPasswordReset(String email, String appBaseUrl) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        String normalizedEmail = email.trim();
        if (normalizedEmail.length() > MAX_EMAIL_LENGTH) {
            return Optional.empty();
        }
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (userOpt.isEmpty() || !Boolean.TRUE.equals(userOpt.get().getActive())) {
            return Optional.empty();
        }
        User user = userOpt.get();
        LocalDateTime now = LocalDateTime.now();
        tokenRepository.invalidateActiveTokensForUser(user.getUserId(), now);

        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        PasswordResetToken entity = new PasswordResetToken();
        entity.setUser(user);
        entity.setTokenHash(sha256Hex(rawToken));
        entity.setCreatedAt(now);
        entity.setExpiresAt(now.plusMinutes(TOKEN_TTL_MINUTES));
        tokenRepository.save(entity);

        String base = (appBaseUrl != null && !appBaseUrl.isBlank()) ? appBaseUrl : "http://localhost:8080";
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        String resetUrl = base + "/reset-password?token=" + rawToken;
        emailService.sendPasswordReset(user, resetUrl);
        return Optional.of(rawToken);
    }

    @Transactional(readOnly = true)
    public boolean isTokenValid(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }
        Optional<PasswordResetToken> opt = tokenRepository.findWithUserByTokenHash(sha256Hex(rawToken.trim()));
        if (opt.isEmpty()) {
            return false;
        }
        PasswordResetToken token = opt.get();
        return token.getUsedAt() == null && token.getExpiresAt().isAfter(LocalDateTime.now());
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()
                || newPassword == null || newPassword.length() < 6
                || newPassword.length() > MAX_PASSWORD_LENGTH
                || SmartBCryptPasswordEncoder.exceedsBcryptLimit(newPassword)) {
            return false;
        }
        String trimmedToken = rawToken.trim();
        String hash = sha256Hex(trimmedToken);
        Optional<PasswordResetToken> opt = tokenRepository.findWithUserByTokenHash(hash);
        if (opt.isEmpty()) {
            return false;
        }
        PasswordResetToken token = opt.get();
        LocalDateTime now = LocalDateTime.now();
        if (token.getUsedAt() != null || !token.getExpiresAt().isAfter(now)) {
            return false;
        }
        int marked = tokenRepository.markUsedIfValid(hash, now);
        if (marked == 0) {
            return false;
        }
        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        userService.expireActiveSessions(user.getUsername());
        return true;
    }

    @Scheduled(fixedDelay = 3_600_000L)
    @Transactional(rollbackFor = Exception.class)
    public int purgeExpiredTokens() {
        return purgeExpiredTokens(LocalDateTime.now());
    }

    @Transactional(rollbackFor = Exception.class)
    public int purgeExpiredTokens(LocalDateTime now) {
        LocalDateTime ref = now != null ? now : LocalDateTime.now();
        int deleted = tokenRepository.deleteExpiredOrOldUsedTokens(ref, ref.minusDays(1));
        if (deleted > 0) {
            log.info("Purged {} expired/used password reset tokens", deleted);
        }
        return deleted;
    }

    public static String sha256Hex(String rawToken) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot hash password reset token", e);
        }
    }
}
