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

    public String renderPaymentReceivedHtml(Order order, String gatewayTransNo) {
        if (order == null) {
            return "";
        }
        String customerName = (order.getUser() != null && order.getUser().getFullName() != null
                && !order.getUser().getFullName().isBlank())
                ? order.getUser().getFullName()
                : order.getReceiverName();
        return renderPaymentReceivedHtml(
                customerName,
                order.getOrderId(),
                order.getPaymentMethod(),
                gatewayTransNo,
                order.getTotalAmount());
    }

    private String renderPaymentReceivedHtml(String customerName,
                                             Integer orderId,
                                             String paymentMethod,
                                             String gatewayTransNo,
                                             Long totalAmount) {
        String safeName = HtmlUtils.htmlEscape(
                (customerName != null && !customerName.isBlank()) ? customerName.trim() : "Quý khách");
        String safeOrderId = orderId != null ? String.valueOf(orderId) : "";
        String safeMethod = HtmlUtils.htmlEscape(
                (paymentMethod != null && !paymentMethod.isBlank()) ? paymentMethod.trim() : "Thanh toán trực tuyến");
        String safeTransNo = HtmlUtils.htmlEscape(
                (gatewayTransNo != null && !gatewayTransNo.isBlank()) ? gatewayTransNo.trim() : "Đã đối soát");
        String safeTotal = HtmlUtils.htmlEscape(formatVnd(totalAmount));
        String safeOrderUrl = HtmlUtils.htmlEscape(normalizeBaseUrl() + "/account/orders/" + safeOrderId);

        return "<!DOCTYPE html>"
                + "<html lang=\"vi\"><head><meta charset=\"UTF-8\"><title>Xác nhận thanh toán SIMMEN</title></head>"
                + "<body style=\"margin:0;padding:24px;background-color:#F7F5F2;font-family:Arial,Helvetica,sans-serif;color:#111111;\">"
                + "<div style=\"max-width:600px;margin:0 auto;background:#FFFFFF;border:1px solid #E5E0D8;border-radius:12px;overflow:hidden;\">"
                + "<div style=\"background:#010002;color:#FEFCFA;padding:24px 28px;\">"
                + "<div style=\"font-size:22px;font-weight:700;letter-spacing:2px;\">SIM<span style=\"color:#B9975B;\">MEN</span></div>"
                + "<div style=\"font-size:12px;color:#A1A1AA;margin-top:4px;\">THỜI TRANG NAM TỐI GIẢN &amp; LỊCH LÃM</div>"
                + "</div>"
                + "<div style=\"padding:28px;\">"
                + "<h1 style=\"font-size:20px;margin:0 0 12px 0;\">Đã nhận thanh toán thành công!</h1>"
                + "<p style=\"font-size:14px;line-height:1.6;margin:0 0 18px 0;\">"
                + "Xin chào <strong>" + safeName + "</strong>,<br>"
                + "SIMMEN đã xác nhận nhận đủ tiền thanh toán cho đơn hàng <strong>#" + safeOrderId + "</strong>. "
                + "Đội ngũ của chúng tôi đang chuẩn bị đóng gói và bàn giao vận chuyển sớm nhất.</p>"
                + "<div style=\"background:#FAF8F5;border:1px solid #EAE4DC;border-radius:8px;padding:16px;margin-bottom:20px;font-size:14px;\">"
                + "<div><strong>Mã đơn hàng:</strong> <span>#" + safeOrderId + "</span></div>"
                + "<div style=\"margin-top:6px;\"><strong>Phương thức thanh toán:</strong> <span>" + safeMethod + "</span></div>"
                + "<div style=\"margin-top:6px;\"><strong>Mã giao dịch ngân hàng:</strong> <span>" + safeTransNo + "</span></div>"
                + "<div style=\"margin-top:10px;font-size:16px;\"><strong>Số tiền đã thanh toán:</strong> "
                + "<span style=\"color:#B9975B;font-weight:700;\">" + safeTotal + "</span></div>"
                + "</div>"
                + "<a href=\"" + safeOrderUrl + "\" "
                + "style=\"display:inline-block;background:#111111;color:#FEFCFA;text-decoration:none;padding:12px 22px;border-radius:8px;font-weight:700;font-size:14px;\">"
                + "Xem chi tiết đơn hàng</a>"
                + "</div>"
                + "<div style=\"background:#F3EFEA;padding:16px 28px;font-size:12px;color:#6B7280;\">"
                + "© 2026 SIMMEN Menswear · 120 Nguyễn Huệ, TP. Huế · Hotline: 0901 000 001"
                + "</div></div></body></html>";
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

    public void sendPaymentReceived(Order order, String gatewayTransNo) {
        if (order == null || order.getUser() == null
                || order.getUser().getEmail() == null || order.getUser().getEmail().isBlank()) {
            return;
        }
        String toEmail = order.getUser().getEmail().trim();
        String customerName = (order.getUser().getFullName() != null && !order.getUser().getFullName().isBlank())
                ? order.getUser().getFullName()
                : order.getReceiverName();
        Integer orderId = order.getOrderId();
        String paymentMethod = order.getPaymentMethod();
        Long totalAmount = order.getTotalAmount();
        String cleanTransNo = gatewayTransNo != null ? gatewayTransNo.trim() : "";

        eventPublisher.publishEvent(new TransactionalEmailEvent(
                toEmail,
                "SIMMEN - Xác nhận đã nhận thanh toán đơn hàng #" + orderId,
                null,
                () -> renderPaymentReceivedHtml(customerName, orderId, paymentMethod, cleanTransNo, totalAmount)));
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
