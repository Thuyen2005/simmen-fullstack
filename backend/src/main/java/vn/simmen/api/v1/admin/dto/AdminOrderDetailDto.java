package vn.simmen.api.v1.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

import vn.simmen.api.v1.dto.OrderItemDto;
import vn.simmen.api.v1.dto.OrderTimelineStepDto;
import vn.simmen.entity.Order;
import vn.simmen.entity.OrderViewItem;
import vn.simmen.entity.PaymentTransaction;
import vn.simmen.entity.User;

public record AdminOrderDetailDto(
        Integer orderId,
        LocalDateTime orderDate,
        Integer customerId,
        String customerUsername,
        String customerFullName,
        String customerEmail,
        String receiverName,
        String receiverPhone,
        String shippingAddress,
        String note,
        String paymentMethod,
        String paymentStatus,
        String paymentStatusLabel,
        String paymentTxnRef,
        String paymentGatewayTransNo,
        LocalDateTime paymentPaidAt,
        boolean canAdminConfirmPayment,
        int status,
        String statusLabel,
        long subtotalAmount,
        long shippingFee,
        long discountAmount,
        String voucherCode,
        long totalAmount,
        List<Integer> allowedNextStatuses,
        List<OrderItemDto> items,
        List<OrderTimelineStepDto> timeline) {

    public static AdminOrderDetailDto from(Order order, List<OrderViewItem> viewItems) {
        return from(order, viewItems, null);
    }

    public static AdminOrderDetailDto from(Order order, List<OrderViewItem> viewItems, PaymentTransaction paymentTx) {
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

        int currentStatus = order.getStatus() != null ? order.getStatus() : 0;
        List<Integer> allowedNext = switch (currentStatus) {
            case Order.STATUS_PENDING -> List.of(Order.STATUS_SHIPPING, Order.STATUS_CANCELLED);
            case Order.STATUS_SHIPPING -> List.of(Order.STATUS_COMPLETED, Order.STATUS_CANCELLED);
            default -> List.of();
        };

        String method = order.getPaymentMethod() != null ? order.getPaymentMethod().trim().toUpperCase() : "";
        boolean isOnlineOrder = "VIETQR".equals(method) || "VNPAY".equals(method);
        boolean canConfirmPayment = isOnlineOrder
                && currentStatus != Order.STATUS_CANCELLED
                && !Order.PAYMENT_PAID.equalsIgnoreCase(order.getPaymentStatus());

        User u = order.getUser();
        return new AdminOrderDetailDto(
                order.getOrderId(),
                order.getOrderDate(),
                u != null ? u.getUserId() : null,
                u != null ? u.getUsername() : "",
                u != null ? u.getFullName() : "",
                u != null ? u.getEmail() : "",
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getShippingAddress(),
                order.getNote(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getPaymentStatusLabel(),
                paymentTx != null ? paymentTx.getTxnRef() : null,
                paymentTx != null ? paymentTx.getGatewayTransNo() : null,
                paymentTx != null ? paymentTx.getPaidAt() : null,
                canConfirmPayment,
                currentStatus,
                order.getStatusLabel(),
                computedSubtotal,
                shipping,
                discount,
                order.getVoucherCode(),
                total,
                allowedNext,
                itemDtos,
                OrderTimelineStepDto.buildFor(order));
    }
}
