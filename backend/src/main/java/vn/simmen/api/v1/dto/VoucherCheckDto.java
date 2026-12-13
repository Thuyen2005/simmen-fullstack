package vn.simmen.api.v1.dto;

public record VoucherCheckDto(
        boolean valid,
        String code,
        long discountAmount,
        long shippingFee,
        long finalTotal,
        String message) {
}
