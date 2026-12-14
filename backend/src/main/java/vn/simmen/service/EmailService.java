package vn.simmen.service;

import java.util.Locale;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import vn.simmen.entity.Order;
import vn.simmen.entity.User;
import vn.simmen.service.TransactionalMailListener.TransactionalEmailEvent;

@Service
public class EmailService {

    private final SpringTemplateEngine templateEngine;
    private final ApplicationEventPublisher eventPublisher;
    private final AppBaseUrlResolver appBaseUrlResolver;

    public EmailService(SpringTemplateEngine templateEngine,
                        ApplicationEventPublisher eventPublisher,
                        AppBaseUrlResolver appBaseUrlResolver) {
        this.templateEngine = templateEngine;
        this.eventPublisher = eventPublisher;
        this.appBaseUrlResolver = appBaseUrlResolver;
    }

    public String renderOrderConfirmationHtml(Order order) {
        String customerName = (order.getUser() != null && order.getUser().getFullName() != null)
                ? order.getUser().getFullName()
                : order.getReceiverName();
        return renderOrderConfirmationHtml(
                customerName,
                order.getOrderId(),
                order.getPaymentMethod(),
                order.getPaymentStatusLabel(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getShippingAddress(),
                order.getTotalAmount());
    }

    private String renderOrderConfirmationHtml(String customerName,
                                               Integer orderId,
                                               String paymentMethod,
                                               String paymentStatusLabel,
                                               String receiverName,
                                               String receiverPhone,
                                               String shippingAddress,
                                               Long totalAmount) {
        Context ctx = new Context(Locale.forLanguageTag("vi-VN"));
        ctx.setVariable("customerName", customerName);
        ctx.setVariable("orderId", orderId);
        ctx.setVariable("paymentMethod", paymentMethod);
        ctx.setVariable("paymentStatusLabel", paymentStatusLabel);
        ctx.setVariable("receiverName", receiverName);
        ctx.setVariable("receiverPhone", receiverPhone);
        ctx.setVariable("shippingAddress", shippingAddress);
        ctx.setVariable("totalFormatted", formatVnd(totalAmount));
        ctx.setVariable("orderUrl", normalizeBaseUrl() + "/account/orders/" + orderId);
        return templateEngine.process("mail/order-confirmation", ctx);
    }

    public String renderOrderStatusHtml(Order order) {
        String customerName = (order.getUser() != null && order.getUser().getFullName() != null)
                ? order.getUser().getFullName()
                : order.getReceiverName();
        int status = order.getStatus() != null ? order.getStatus() : Order.STATUS_PENDING;
        return renderOrderStatusHtml(
                customerName,
                order.getOrderId(),
                status,
                order.getStatusLabel(),
                order.getTotalAmount());
    }

    private String renderOrderStatusHtml(String customerName,
                                         Integer orderId,
                                         int status,
                                         String statusLabel,
                                         Long totalAmount) {
        Context ctx = new Context(Locale.forLanguageTag("vi-VN"));
        String statusMessage = switch (status) {
            case Order.STATUS_SHIPPING -> "Đơn hàng của bạn đang được bàn giao cho đơn vị vận chuyển.";
            case Order.STATUS_COMPLETED -> "Đơn hàng đã giao thành công. Bạn đã được tích lũy điểm thành viên SIMMEN!";
            case Order.STATUS_CANCELLED -> "Đơn hàng đã được hủy và tồn kho sản phẩm đã được hoàn lại.";
            default -> "Đơn hàng của bạn đang được xử lý tại SIMMEN.";
        };
        ctx.setVariable("customerName", customerName);
        ctx.setVariable("orderId", orderId);
        ctx.setVariable("statusLabel", statusLabel);
        ctx.setVariable("statusMessage", statusMessage);
        ctx.setVariable("totalFormatted", formatVnd(totalAmount));
        ctx.setVariable("orderUrl", normalizeBaseUrl() + "/account/orders/" + orderId);
        return templateEngine.process("mail/order-status", ctx);
    }

    public String renderPasswordResetHtml(User user, String resetUrl) {
        String fullName = user.getFullName() != null ? user.getFullName() : user.getUsername();
        return renderPasswordResetHtml(fullName, user.getUsername(), resetUrl);
    }

    private String renderPasswordResetHtml(String fullName, String username, String resetUrl) {
        Context ctx = new Context(Locale.forLanguageTag("vi-VN"));
        ctx.setVariable("fullName", fullName);
        ctx.setVariable("username", username);
        ctx.setVariable("resetUrl", resetUrl);
        return templateEngine.process("mail/reset-password", ctx);
    }

    public String renderRegistrationOtpHtml(String fullName, String email, String otpCode, int ttlMinutes) {
        Context ctx = new Context(Locale.forLanguageTag("vi-VN"));
        ctx.setVariable("fullName", (fullName != null && !fullName.isBlank()) ? fullName.trim() : "Quý khách");
        ctx.setVariable("email", email);
        ctx.setVariable("otpCode", otpCode);
        ctx.setVariable("ttlMinutes", ttlMinutes);
        return templateEngine.process("mail/register-otp", ctx);
    }

    public void sendOrderConfirmation(Order order) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) {
            return;
        }
        String toEmail = order.getUser().getEmail();
        String customerName = order.getUser().getFullName() != null ? order.getUser().getFullName() : order.getReceiverName();
        Integer orderId = order.getOrderId();
        String paymentMethod = order.getPaymentMethod();
        String paymentStatusLabel = order.getPaymentStatusLabel();
        String receiverName = order.getReceiverName();
        String receiverPhone = order.getReceiverPhone();
        String shippingAddress = order.getShippingAddress();
        Long totalAmount = order.getTotalAmount();

        eventPublisher.publishEvent(new TransactionalEmailEvent(
                toEmail,
                "SIMMEN - Xác nhận đơn hàng #" + orderId,
                null,
                () -> renderOrderConfirmationHtml(
                        customerName, orderId, paymentMethod, paymentStatusLabel,
                        receiverName, receiverPhone, shippingAddress, totalAmount)));
    }

    public void sendOrderStatusUpdated(Order order) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) {
            return;
        }
        String toEmail = order.getUser().getEmail();
        String customerName = order.getUser().getFullName() != null ? order.getUser().getFullName() : order.getReceiverName();
        Integer orderId = order.getOrderId();
        int status = order.getStatus() != null ? order.getStatus() : Order.STATUS_PENDING;
        String statusLabel = order.getStatusLabel();
        Long totalAmount = order.getTotalAmount();

        eventPublisher.publishEvent(new TransactionalEmailEvent(
                toEmail,
                "SIMMEN - Cập nhật đơn hàng #" + orderId + " (" + statusLabel + ")",
                null,
                () -> renderOrderStatusHtml(customerName, orderId, status, statusLabel, totalAmount)));
    }

    public void sendPasswordReset(User user, String resetUrl) {
        if (user == null || user.getEmail() == null || user.getEmail().isBlank()) {
            return;
        }
        String toEmail = user.getEmail();
        String fullName = user.getFullName() != null ? user.getFullName() : user.getUsername();
        String username = user.getUsername();

        eventPublisher.publishEvent(new TransactionalEmailEvent(
                toEmail,
                "SIMMEN - Yêu cầu đặt lại mật khẩu",
                null,
                () -> renderPasswordResetHtml(fullName, username, resetUrl)));
    }

    public void sendRegistrationOtp(String toEmail, String fullName, String otpCode, int ttlMinutes) {
        if (toEmail == null || toEmail.isBlank() || otpCode == null || otpCode.isBlank()) {
            return;
        }
        String cleanEmail = toEmail.trim();
        String safeName = (fullName != null && !fullName.isBlank()) ? fullName.trim() : "Quý khách";
        eventPublisher.publishEvent(new TransactionalEmailEvent(
                cleanEmail,
                "SIMMEN - Mã xác thực đăng ký tài khoản: " + otpCode,
                null,
                () -> renderRegistrationOtpHtml(safeName, cleanEmail, otpCode, ttlMinutes)));
    }

    public void sendStockAlertNotification(String toEmail,
                                             Integer productId,
                                             String productName,
                                             String size,
                                             String colorName) {
        if (toEmail == null || toEmail.isBlank() || productId == null) {
            return;
        }
        String safeProductName = HtmlUtils.htmlEscape(
                productName != null && !productName.isBlank() ? productName : ("Sản phẩm #" + productId));
        String variantLabel = buildVariantLabel(size, colorName);
        String safeVariant = variantLabel.isEmpty() ? "" : " (" + HtmlUtils.htmlEscape(variantLabel) + ")";
        String productUrl = HtmlUtils.htmlEscape(normalizeBaseUrl() + "/products/" + productId);

        eventPublisher.publishEvent(new TransactionalEmailEvent(
                toEmail,
                "SIMMEN - Sản phẩm bạn quan tâm đã có hàng trở lại",
                null,
                () -> "<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:0 auto;color:#111;\">"
                        + "<p style=\"letter-spacing:0.2em;font-size:11px;color:#b9975b;text-transform:uppercase;\">SIMMEN MENSWEAR</p>"
                        + "<h2 style=\"font-weight:600;margin:8px 0;\">Thiết kế bạn chờ đợi đã sẵn sàng</h2>"
                        + "<p>Mẫu <strong>" + safeProductName + safeVariant + "</strong> vừa được bổ sung tồn kho tại hệ thống SIMMEN.</p>"
                        + "<p style=\"margin:24px 0;\"><a href=\"" + productUrl
                        + "\" style=\"background:#111;color:#fff;padding:12px 24px;border-radius:999px;text-decoration:none;font-size:13px;\">Xem thiết kế ngay</a></p>"
                        + "<p style=\"font-size:12px;color:#666;\">Số lượng có hạn — cảm ơn bạn đã đồng hành cùng SIMMEN.</p>"
                        + "</div>"));
    }

    private String buildVariantLabel(String size, String colorName) {
        StringBuilder sb = new StringBuilder();
        if (size != null && !size.isBlank()) {
            sb.append("Size ").append(size.trim());
        }
        if (colorName != null && !colorName.isBlank()) {
            if (!sb.isEmpty()) {
                sb.append(" • ");
            }
            sb.append(colorName.trim());
        }
        return sb.toString();
    }

    private String normalizeBaseUrl() {
        return appBaseUrlResolver.resolve(null);
    }

    private String formatVnd(Long amount) {
        long val = amount != null ? amount : 0L;
        return String.format("%,d", val).replace(',', '.') + "đ";
    }
}
