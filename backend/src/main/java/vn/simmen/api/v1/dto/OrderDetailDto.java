package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;
import java.util.List;

import vn.simmen.entity.Order;
import vn.simmen.entity.OrderViewItem;

public record OrderDetailDto(
        Integer orderId,
        LocalDateTime orderDate,
        String receiverName,
        String receiverPhone,
        String shippingAddress,
        String note,
        String paymentMethod,
        String paymentStatus,
        String paymentStatusLabel,
        Integer status,
        String statusLabel,
        Long subtotalAmount,
        Long shippingFee,
        Long discountAmount,
        String voucherCode,
        Long totalAmount,
        boolean cancellable,
        boolean onlinePending,
        String paymentPagePath,
        List<OrderItemDto> items,
        List<OrderTimelineStepDto> timeline) {

    public static OrderDetailDto from(Order order, List<OrderViewItem> viewItems) {
        List<OrderItemDto> itemDtos = viewItems != null
                ? viewItems.stream().map(OrderItemDto::from).toList()
                : List.of();
        long shipping = order.getShippingFee() != null ? order.getShippingFee() : 0L;
        long discount = order.getDiscountAmount() != null ? order.getDiscountAmount() : 0L;
        long total = order.getTotalAmount() != null ? order.getTotalAmount() : 0L;

        long computedSubtotal = 0L;
        for (OrderItemDto item : itemDtos) {
            if (item.subTotal() != null) {
                computedSubtotal += item.subTotal();
            }
        }
        if (itemDtos.isEmpty()) {
            computedSubtotal = Math.max(0L, total + discount - shipping);
        }

        boolean onlinePending = order.getStatus() != null
                && order.getStatus() == Order.STATUS_PENDING
                && !"COD".equalsIgnoreCase(order.getPaymentMethod())
                && !Order.PAYMENT_PAID.equalsIgnoreCase(order.getPaymentStatus());

        return new OrderDetailDto(
                order.getOrderId(),
                order.getOrderDate(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getShippingAddress(),
                order.getNote(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getPaymentStatusLabel(),
                order.getStatus(),
                order.getStatusLabel(),
                computedSubtotal,
                shipping,
                discount,
                order.getVoucherCode(),
                total,
                order.isCancellable(),
                onlinePending,
                onlinePending ? "/payment/" + order.getOrderId() : null,
                itemDtos,
                OrderTimelineStepDto.buildFor(order));
    }
}
