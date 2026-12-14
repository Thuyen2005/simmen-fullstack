package vn.simmen.api.v1.dto;

public record RegisterOtpChallengeResponse(
        String maskedEmail,
        int expiresInSeconds,
        int resendCooldownSeconds,
        boolean otpRequired
) {}
