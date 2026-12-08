package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import vn.simmen.entity.Order;
import vn.simmen.entity.OrderViewItem;

public record OrderTrackDto(
        Integer orderId,
        LocalDateTime orderDate,
        String maskedReceiverName,
        String maskedReceiverPhone,
        String maskedShippingAddress,
        String paymentMethod,
        String paymentStatus,
        String paymentStatusLabel,
        Integer status,
        String statusLabel,
        Long shippingFee,
        Long discountAmount,
        Long totalAmount,
        int totalItemsCount,
        List<OrderTimelineStepDto> timeline,
        List<OrderItemDto> items) {

    public static OrderTrackDto from(Order order, List<OrderViewItem> viewItems) {
        List<OrderItemDto> itemDtos = viewItems != null
                ? viewItems.stream().map(OrderItemDto::from).toList()
                : List.of();
        int totalItems = itemDtos.stream()
                .mapToInt(item -> item.quantity() != null ? item.quantity() : 0)
                .sum();

        return new OrderTrackDto(
                order.getOrderId(),
                order.getOrderDate(),
                maskName(order.getReceiverName()),
                maskPhone(order.getReceiverPhone()),
                maskAddress(order.getShippingAddress()),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getPaymentStatusLabel(),
                order.getStatus(),
                order.getStatusLabel(),
                order.getShippingFee() != null ? order.getShippingFee() : 0L,
                order.getDiscountAmount() != null ? order.getDiscountAmount() : 0L,
                order.getTotalAmount() != null ? order.getTotalAmount() : 0L,
                totalItems,
                OrderTimelineStepDto.buildFor(order),
                itemDtos);
    }

    static String maskName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "***";
        }
        String[] parts = raw.trim().split("\\s+");
        List<String> masked = new ArrayList<>(parts.length);
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            masked.add(part.substring(0, 1) + "***");
        }
        return masked.isEmpty() ? "***" : String.join(" ", masked);
    }

    static String maskPhone(String raw) {
        if (raw == null || raw.isBlank()) {
            return "***";
        }
        String clean = raw.trim();
        if (clean.length() <= 6) {
            return clean.charAt(0) + "****";
        }
        return clean.substring(0, 3) + "****" + clean.substring(clean.length() - 3);
    }

    static String maskAddress(String raw) {
        if (raw == null || raw.isBlank()) {
            return "***";
        }
        String clean = raw.trim();
        int firstComma = clean.indexOf(',');
        if (firstComma >= 0 && firstComma < clean.length() - 1) {
            return "***" + clean.substring(firstComma);
        }
        return "***";
    }
}
