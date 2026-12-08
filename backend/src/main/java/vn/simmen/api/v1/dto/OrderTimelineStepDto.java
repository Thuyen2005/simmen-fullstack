package vn.simmen.api.v1.dto;

import java.util.List;

import vn.simmen.entity.Order;

public record OrderTimelineStepDto(
        String key,
        String label,
        boolean done,
        boolean current,
        String description) {

    public static List<OrderTimelineStepDto> buildFor(Order order) {
        int status = order.getStatus() != null ? order.getStatus() : Order.STATUS_PENDING;
        boolean isCod = "COD".equalsIgnoreCase(order.getPaymentMethod());
        boolean isPaid = Order.PAYMENT_PAID.equalsIgnoreCase(order.getPaymentStatus());

        if (status == Order.STATUS_CANCELLED) {
            return List.of(
                    new OrderTimelineStepDto(
                            "PLACED",
                            "Đặt hàng thành công",
                            true,
                            false,
                            "Hệ thống đã ghi nhận đơn hàng #" + order.getOrderId() + "."),
                    new OrderTimelineStepDto(
                            "CANCELLED",
                            "Đơn hàng đã hủy",
                            true,
                            true,
                            "Đơn hàng đã hủy và hoàn lại tồn kho (nếu có)."));
        }

        boolean confirmedDone = isCod || isPaid || status >= Order.STATUS_SHIPPING;
        boolean shippingDone = status >= Order.STATUS_SHIPPING;
        boolean completedDone = status >= Order.STATUS_COMPLETED;

        String currentKey;
        if (completedDone) {
            currentKey = "COMPLETED";
        } else if (shippingDone) {
            currentKey = "SHIPPING";
        } else if (confirmedDone) {
            currentKey = "CONFIRMED";
        } else {
            currentKey = "PLACED";
        }

        String paymentDesc = isCod
                ? "Thanh toán khi nhận hàng (COD)."
                : (isPaid ? "Đã thanh toán trực tuyến thành công." : "Đang chờ xác nhận thanh toán trực tuyến.");

        return List.of(
                new OrderTimelineStepDto(
                        "PLACED",
                        "Đặt hàng",
                        true,
                        "PLACED".equals(currentKey),
                        "Đã tiếp nhận thông tin đơn hàng."),
                new OrderTimelineStepDto(
                        "CONFIRMED",
                        "Xác nhận & Đóng gói",
                        confirmedDone,
                        "CONFIRMED".equals(currentKey),
                        paymentDesc),
                new OrderTimelineStepDto(
                        "SHIPPING",
                        "Đang vận chuyển",
                        shippingDone,
                        "SHIPPING".equals(currentKey),
                        shippingDone ? "Đơn vị vận chuyển đang giao kiện hàng." : "Chờ bàn giao cho đơn vị vận chuyển."),
                new OrderTimelineStepDto(
                        "COMPLETED",
                        "Giao thành công",
                        completedDone,
                        "COMPLETED".equals(currentKey),
                        completedDone ? "Đơn hàng đã giao hoàn tất." : "Dự kiến giao trong 2–4 ngày làm việc."));
    }
}
