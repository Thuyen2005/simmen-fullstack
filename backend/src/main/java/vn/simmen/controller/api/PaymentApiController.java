package vn.simmen.controller.api;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.simmen.entity.Order;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.OrderDetailData;
import vn.simmen.service.OrderService.OrderNotFoundException;
import vn.simmen.service.PaymentGatewayService;
import vn.simmen.service.PaymentGatewayService.IpnResult;

@RestController
@RequestMapping("/api/payments")
public class PaymentApiController {

    private final OrderService orderService;
    private final PaymentGatewayService paymentGatewayService;

    public PaymentApiController(OrderService orderService,
                                PaymentGatewayService paymentGatewayService) {
        this.orderService = orderService;
        this.paymentGatewayService = paymentGatewayService;
    }

    @GetMapping("/{orderId}/status")
    public ResponseEntity<Map<String, Object>> paymentStatus(
            @PathVariable("orderId") Integer orderId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("status", 401, "message", "Vui lòng đăng nhập."));
        }
        try {
            OrderDetailData detailData = orderService.getCustomerOrderDetail(orderId, principal.getUserId());
            Order order = detailData.order();
            return ResponseEntity.ok(Map.of(
                    "orderId", orderId,
                    "orderStatus", order.getStatus(),
                    "paymentStatus", order.getPaymentStatus(),
                    "paymentStatusLabel", order.getPaymentStatusLabel()));
        } catch (OrderNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("status", 404, "message", "Không tìm thấy đơn hàng."));
        }
    }

    @GetMapping("/vnpay-ipn")
    public ResponseEntity<Map<String, String>> vnpayIpn(@RequestParam Map<String, String> params) {
        IpnResult result = paymentGatewayService.handleVnpayIpn(params);
        return ResponseEntity.ok(Map.of(
                "RspCode", result.rspCode(),
                "Message", result.message()));
    }
}
