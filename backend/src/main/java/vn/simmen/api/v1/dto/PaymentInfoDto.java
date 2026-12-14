package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;

public record PaymentInfoDto(
        Integer orderId,
        String txnRef,
        String provider,
        Long amount,
        String paymentStatus,
        String paymentStatusLabel,
        String txStatus,
        Integer orderStatus,
        String orderStatusLabel,
        LocalDateTime expiresAt,
        long expiresAtEpochMs,
        LocalDateTime paidAt,
        String gatewayTransNo,
        String vietqrImageUrl,
        String vietqrBankId,
        String vietqrAccountNo,
        String vietqrAccountName,
        String vnpayUrl,
        boolean sandboxConfirmEnabled,
        boolean vnpayEnabled,
        boolean vietqrWebhookConfigured) {
}
