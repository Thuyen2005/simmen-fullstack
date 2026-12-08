package vn.simmen.api.v1.dto;

public record VnpayVerifyDto(
        Integer orderId,
        boolean paid,
        String rspCode,
        String message,
        String paymentStatus,
        Integer orderStatus) {
}
