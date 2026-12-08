package vn.simmen.controller;

import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import vn.simmen.entity.Order;
import vn.simmen.entity.PaymentTransaction;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.AppBaseUrlResolver;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.OrderDetailData;
import vn.simmen.service.OrderService.OrderNotFoundException;
import vn.simmen.service.PaymentGatewayService;
import vn.simmen.service.PaymentGatewayService.IpnResult;

@Controller
public class PaymentController {

    private final OrderService orderService;
    private final PaymentGatewayService paymentGatewayService;
    private final AppBaseUrlResolver appBaseUrlResolver;

    public PaymentController(OrderService orderService,
                             PaymentGatewayService paymentGatewayService,
                             AppBaseUrlResolver appBaseUrlResolver) {
        this.orderService = orderService;
        this.paymentGatewayService = paymentGatewayService;
        this.appBaseUrlResolver = appBaseUrlResolver;
    }

    @GetMapping("/payment/{orderId}")
    public String paymentPage(@PathVariable("orderId") Integer orderId,
                              @AuthenticationPrincipal SimmenUserDetails principal,
                              HttpServletRequest request,
                              Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        OrderDetailData detailData;
        try {
            detailData = orderService.getCustomerOrderDetail(orderId, principal.getUserId());
        } catch (OrderNotFoundException e) {
            return "redirect:/orders?error=not_found";
        }
        Order order = detailData.order();
        Optional<PaymentTransaction> txOpt = paymentGatewayService.findByOrderId(orderId);
        if (txOpt.isEmpty()) {
            return "redirect:/orders/" + orderId;
        }
        PaymentTransaction tx = txOpt.get();
        String baseUrl = appBaseUrlResolver.resolve(request);
        String returnUrl = baseUrl + "/api/payments/vnpay-return";
        String vnpayUrl = paymentGatewayService.buildVnpayPaymentUrl(order, tx, returnUrl, request.getRemoteAddr());
        long expiresAtEpochMs = tx.getExpiresAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

        model.addAttribute("order", order);
        model.addAttribute("tx", tx);
        model.addAttribute("vietqrImageUrl", paymentGatewayService.buildVietQrImageUrl(order, tx));
        model.addAttribute("vietqrBankId", paymentGatewayService.getVietqrBankId());
        model.addAttribute("vietqrAccountNo", paymentGatewayService.getVietqrAccountNo());
        model.addAttribute("vietqrAccountName", paymentGatewayService.getVietqrAccountName());
        model.addAttribute("vnpayUrl", vnpayUrl);
        model.addAttribute("expiresAtEpochMs", expiresAtEpochMs);
        model.addAttribute("sandboxConfirmEnabled", paymentGatewayService.isSandboxConfirmEnabled());
        model.addAttribute("pageTitle", "Thanh toán đơn #" + orderId + " - SIMMEN");
        return "payment";
    }

    @PostMapping("/payment/{orderId}/sandbox-confirm")
    public String confirmSandbox(@PathVariable("orderId") Integer orderId,
                                 @AuthenticationPrincipal SimmenUserDetails principal,
                                 RedirectAttributes redirectAttributes) {
        if (principal == null) {
            return "redirect:/login";
        }
        boolean confirmed = paymentGatewayService.confirmSandboxPayment(orderId, principal.getUserId());
        if (confirmed) {
            redirectAttributes.addFlashAttribute("msg", "payment_paid");
            return "redirect:/orders/" + orderId + "?msg=payment_paid";
        }
        return "redirect:/payment/" + orderId + "?error=cannot_confirm";
    }

    @GetMapping("/api/payments/vnpay-return")
    public String vnpayReturn(@RequestParam Map<String, String> params) {
        IpnResult result = paymentGatewayService.handleVnpayIpn(params);
        if (result.orderId() != null && result.paid()) {
            return "redirect:/orders/" + result.orderId() + "?msg=payment_paid";
        }
        if (result.orderId() != null) {
            return "redirect:/payment/" + result.orderId() + "?error=payment_failed";
        }
        return "redirect:/orders?error=payment_failed";
    }
}
