package vn.simmen.api.v1;

import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import vn.simmen.api.v1.common.ApiConflictException;
import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.dto.PaymentConfigDto;
import vn.simmen.api.v1.dto.PaymentInfoDto;
import vn.simmen.api.v1.dto.PaymentStatusPollDto;
import vn.simmen.api.v1.dto.VietqrWebhookPayload;
import vn.simmen.api.v1.dto.VnpayVerifyDto;
import vn.simmen.entity.Order;
import vn.simmen.entity.PaymentTransaction;
import vn.simmen.repository.OrderRepository;
import vn.simmen.security.ClientIpResolver;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.AppBaseUrlResolver;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.OrderDetailData;
import vn.simmen.service.PaymentGatewayService;
import vn.simmen.service.PaymentGatewayService.IpnResult;
import vn.simmen.service.PaymentGatewayService.WebhookResult;

@RestController
@RequestMapping("/api/v1/payments")
public class V1PaymentController {

    private final OrderService orderService;
    private final PaymentGatewayService paymentGatewayService;
    private final OrderRepository orderRepository;
    private final AppBaseUrlResolver appBaseUrlResolver;
    private final ClientIpResolver clientIpResolver;

    public V1PaymentController(OrderService orderService,
                               PaymentGatewayService paymentGatewayService,
                               OrderRepository orderRepository,
                               AppBaseUrlResolver appBaseUrlResolver,
                               ClientIpResolver clientIpResolver) {
        this.orderService = orderService;
        this.paymentGatewayService = paymentGatewayService;
        this.orderRepository = orderRepository;
        this.appBaseUrlResolver = appBaseUrlResolver;
        this.clientIpResolver = clientIpResolver;
    }

    @GetMapping("/config")
    public ResponseEntity<ApiResponse<PaymentConfigDto>> getPaymentConfig() {
        PaymentConfigDto config = new PaymentConfigDto(
                true,
                paymentGatewayService.isVnpayEnabled(),
                paymentGatewayService.isSandboxConfirmEnabled(),
                paymentGatewayService.isVietqrWebhookConfigured(),
                paymentGatewayService.getVietqrBankId());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(config));
    }

    @PostMapping("/vietqr-webhook")
    public ResponseEntity<Map<String, Object>> receiveVietqrWebhook(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Webhook-Secret", required = false) String webhookSecret,
            @RequestBody(required = false) VietqrWebhookPayload payload) {
        if (!paymentGatewayService.verifyVietqrWebhookAuth(authorization, webhookSecret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "success", false,
                            "message", "Invalid webhook credentials"));
        }
        WebhookResult result = paymentGatewayService.handleVietqrWebhook(payload);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", result.success());
        body.put("status", result.status());
        body.put("message", result.message());
        body.put("paid", result.paid());
        if (result.orderId() != null) {
            body.put("orderId", result.orderId());
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(body);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<PaymentInfoDto>> getPaymentInfo(
            @PathVariable("orderId") Integer orderId,
            @AuthenticationPrincipal SimmenUserDetails principal,
            HttpServletRequest request) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        OrderDetailData detailData = orderService.getCustomerOrderDetail(orderId, principal.getUserId());
        Order order = detailData.order();
        PaymentTransaction tx = paymentGatewayService.findByOrderId(orderId)
                .orElseThrow(() -> new ApiResourceNotFoundException(
                        "Đơn hàng #" + orderId + " không có giao dịch thanh toán trực tuyến."));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(buildPaymentInfo(order, tx, request)));
    }

    @GetMapping("/{orderId}/status")
    public ResponseEntity<ApiResponse<PaymentStatusPollDto>> getPaymentStatus(
            @PathVariable("orderId") Integer orderId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        OrderDetailData detailData = orderService.getCustomerOrderDetail(orderId, principal.getUserId());
        Order order = detailData.order();
        PaymentStatusPollDto dto = new PaymentStatusPollDto(
                orderId,
                order.getStatus(),
                order.getPaymentStatus(),
                order.getPaymentStatusLabel());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(dto));
    }

    @PostMapping("/{orderId}/sandbox-confirm")
    public ResponseEntity<ApiResponse<PaymentInfoDto>> confirmSandbox(
            @PathVariable("orderId") Integer orderId,
            @AuthenticationPrincipal SimmenUserDetails principal,
            HttpServletRequest request) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        orderService.getCustomerOrderDetail(orderId, principal.getUserId());

        boolean confirmed = paymentGatewayService.confirmSandboxPayment(orderId, principal.getUserId());
        if (!confirmed) {
            throw new ApiConflictException(
                    "Không thể xác nhận thanh toán sandbox cho đơn hàng #" + orderId
                            + " (giao dịch đã hoàn tất, đã hết hạn hoặc tính năng sandbox đang tắt).");
        }

        OrderDetailData refreshed = orderService.getCustomerOrderDetail(orderId, principal.getUserId());
        PaymentTransaction tx = paymentGatewayService.findByOrderId(orderId)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy giao dịch thanh toán."));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã xác nhận thanh toán thành công!", buildPaymentInfo(refreshed.order(), tx, request)));
    }

    @GetMapping("/vnpay-verify")
    public ResponseEntity<ApiResponse<VnpayVerifyDto>> verifyVnpayReturn(
            @RequestParam Map<String, String> params) {
        IpnResult result = paymentGatewayService.handleVnpayIpn(params);
        String paymentStatus = null;
        Integer orderStatus = null;
        if (result.orderId() != null) {
            Order order = orderRepository.findHeaderByOrderId(result.orderId()).orElse(null);
            if (order != null) {
                paymentStatus = order.getPaymentStatus();
                orderStatus = order.getStatus();
            }
        }
        VnpayVerifyDto dto = new VnpayVerifyDto(
                result.orderId(),
                result.paid(),
                result.rspCode(),
                result.message(),
                paymentStatus,
                orderStatus);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(result.message(), dto));
    }

    private PaymentInfoDto buildPaymentInfo(Order order, PaymentTransaction tx, HttpServletRequest request) {
        String baseUrl = appBaseUrlResolver.resolve(request);
        String returnUrl = baseUrl + "/payment/vnpay-return";
        String clientIp = clientIpResolver.extractClientIp(request);
        boolean vnpayEnabled = paymentGatewayService.isVnpayEnabled();
        String vnpayUrl = vnpayEnabled
                ? paymentGatewayService.buildVnpayPaymentUrl(order, tx, returnUrl, clientIp)
                : "";
        long expiresAtEpochMs = tx.getExpiresAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

        return new PaymentInfoDto(
                order.getOrderId(),
                tx.getTxnRef(),
                tx.getProvider(),
                tx.getAmount(),
                order.getPaymentStatus(),
                order.getPaymentStatusLabel(),
                tx.getStatus(),
                order.getStatus(),
                order.getStatusLabel(),
                tx.getExpiresAt(),
                expiresAtEpochMs,
                tx.getPaidAt(),
                tx.getGatewayTransNo(),
                paymentGatewayService.buildVietQrImageUrl(order, tx),
                paymentGatewayService.getVietqrBankId(),
                paymentGatewayService.getVietqrAccountNo(),
                paymentGatewayService.getVietqrAccountName(),
                vnpayUrl,
                paymentGatewayService.isSandboxConfirmEnabled(),
                vnpayEnabled,
                paymentGatewayService.isVietqrWebhookConfigured());
    }
}
