package vn.simmen.api.v1.dto;

import java.util.List;

public record CartPayloadDto(
        String status,
        String message,
        int totalItems,
        long totalAmount,
        long shippingFee,
        long freeshipThreshold,
        long remainingForFreeship,
        int freeshipPercent,
        List<CartItemDto> items,
        List<String> syncNotices) {
}
