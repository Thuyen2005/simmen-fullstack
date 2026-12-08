package vn.simmen.api.v1.admin.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.Order;
import vn.simmen.entity.User;

public record AdminOrderSummaryDto(
        Integer orderId,
        LocalDateTime orderDate,
        Integer customerId,
        String customerUsername,
        String customerFullName,
        String receiverName,
        String receiverPhone,
        String shippingAddress,
        String paymentMethod,
        String paymentStatus,
        String paymentStatusLabel,
        int status,
        String statusLabel,
        long shippingFee,
        long discountAmount,
        String voucherCode,
        long totalAmount,
        int totalQuantity) {

    public static AdminOrderSummaryDto from(Order o, int totalQuantity) {
        User u = o.getUser();
        return new AdminOrderSummaryDto(
                o.getOrderId(),
                o.getOrderDate(),
                u != null ? u.getUserId() : null,
                u != null ? u.getUsername() : "",
                u != null ? u.getFullName() : "",
                o.getReceiverName(),
                o.getReceiverPhone(),
                o.getShippingAddress(),
                o.getPaymentMethod(),
                o.getPaymentStatus(),
                o.getPaymentStatusLabel(),
                o.getStatus() != null ? o.getStatus() : 0,
                o.getStatusLabel(),
                o.getShippingFee() != null ? o.getShippingFee() : 0L,
                o.getDiscountAmount() != null ? o.getDiscountAmount() : 0L,
                o.getVoucherCode(),
                o.getTotalAmount() != null ? o.getTotalAmount() : 0L,
                totalQuantity);
    }
}
