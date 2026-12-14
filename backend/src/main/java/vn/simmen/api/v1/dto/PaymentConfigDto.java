package vn.simmen.api.v1.dto;

public record PaymentConfigDto(
        boolean vietqrEnabled,
        boolean vnpayEnabled,
        boolean sandboxConfirmEnabled,
        boolean vietqrWebhookConfigured,
        String vietqrBankId) {
}
