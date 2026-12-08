package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.Order;

public record OrderSummaryDto(
        Integer orderId,
        LocalDateTime orderDate,
        String receiverName,
        String receiverPhone,
        String shippingAddress,
        String paymentMethod,
        String paymentStatus,
        String paymentStatusLabel,
        Integer status,
        String statusLabel,
        Long shippingFee,
        Long discountAmount,
        String voucherCode,
        Long totalAmount,
        int totalQuantity,
        boolean cancellable,
        boolean onlinePending) {

    public static OrderSummaryDto from(Order order, int totalQuantity) {
        boolean isOnlinePending = order.getStatus() != null
                && order.getStatus() == Order.STATUS_PENDING
                && !"COD".equalsIgnoreCase(order.getPaymentMethod())
                && !Order.PAYMENT_PAID.equalsIgnoreCase(order.getPaymentStatus());

        return new OrderSummaryDto(
                order.getOrderId(),
                order.getOrderDate(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getShippingAddress(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getPaymentStatusLabel(),
                order.getStatus(),
                order.getStatusLabel(),
                order.getShippingFee() != null ? order.getShippingFee() : 0L,
                order.getDiscountAmount() != null ? order.getDiscountAmount() : 0L,
                order.getVoucherCode(),
                order.getTotalAmount() != null ? order.getTotalAmount() : 0L,
                totalQuantity,
                order.isCancellable(),
                isOnlinePending);
    }
}
