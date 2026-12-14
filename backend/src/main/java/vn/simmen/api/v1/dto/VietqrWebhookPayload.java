package vn.simmen.api.v1.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record VietqrWebhookPayload(
        Long id,
        String gateway,
        String transactionDate,
        String accountNumber,
        String code,
        String content,
        String transferType,
        Long transferAmount,
        Long accumulated,
        String subAccount,
        String referenceCode,
        String description) {
}
