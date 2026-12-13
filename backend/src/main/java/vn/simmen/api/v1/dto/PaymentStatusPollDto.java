package vn.simmen.api.v1.dto;

public record PaymentStatusPollDto(
        Integer orderId,
        Integer orderStatus,
        String paymentStatus,
        String paymentStatusLabel) {
}
