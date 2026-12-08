package vn.simmen.controller;

import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import vn.simmen.dto.CheckoutRequest;
import vn.simmen.entity.Order;
import vn.simmen.entity.User;
import vn.simmen.model.ShoppingCart;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.CartService;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.EmptyCartException;
import vn.simmen.service.OrderService.OrderBusinessException;
import vn.simmen.service.UserService;
import vn.simmen.service.VoucherService;

@Controller
@RequestMapping("/checkout")
public class CheckoutController {

    public static final String CHECKOUT_TOKEN_SESSION_KEY = "SIMMEN_CHECKOUT_TOKEN";

    private final CartService cartService;
    private final OrderService orderService;
    private final UserService userService;
    private final VoucherService voucherService;

    public CheckoutController(CartService cartService,
                              OrderService orderService,
                              UserService userService,
                              VoucherService voucherService) {
        this.cartService = cartService;
        this.orderService = orderService;
        this.userService = userService;
        this.voucherService = voucherService;
    }

    @GetMapping
    public String showCheckout(@AuthenticationPrincipal SimmenUserDetails principal,
                               @RequestParam(name = "voucher", required = false) String voucherParam,
                               HttpSession session,
                               Model model) {
        ShoppingCart cart = cartService.syncCartWithDatabase(session);
        if (cart.isEmpty()) {
            return "redirect:/cart?warn=empty_checkout";
        }

        if (!model.containsAttribute("checkoutRequest")) {
            CheckoutRequest req = new CheckoutRequest();
            if (principal != null) {
                User user = userService.findById(principal.getUserId()).orElse(null);
                if (user != null) {
                    req.setReceiverName(user.getFullName());
                    req.setReceiverPhone(user.getPhone());
                    req.setShippingAddress(user.getAddress());
                }
            }
            if (voucherParam != null && !voucherParam.isBlank()) {
                req.setVoucherCode(voucherParam.trim().toUpperCase());
            }
            model.addAttribute("checkoutRequest", req);
        }

        populateCheckoutViewModel(model, cart, session);
        return "checkout";
    }

    @PostMapping
    public String placeOrder(@AuthenticationPrincipal SimmenUserDetails principal,
                             @Valid @ModelAttribute("checkoutRequest") CheckoutRequest checkoutRequest,
                             BindingResult bindingResult,
                             @RequestParam(name = "checkoutToken", required = false) String checkoutToken,
                             HttpSession session,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (principal == null) {
            return "redirect:/login";
        }
        if (!consumeCheckoutToken(session, checkoutToken)) {
            ShoppingCart currentCart = cartService.syncCartWithDatabase(session);
            if (currentCart.isEmpty()) {
                return "redirect:/orders?warn=duplicate_submit";
            }
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Phiên xác nhận đơn hàng đã hết hạn hoặc đã được gửi trước đó. Vui lòng xác nhận lại.");
            return "redirect:/checkout";
        }

        ShoppingCart cart = cartService.syncCartWithDatabase(session);
        if (cart.isEmpty()) {
            return "redirect:/cart?warn=empty_checkout";
        }

        if (bindingResult.hasErrors()) {
            populateCheckoutViewModel(model, cart, session);
            return "checkout";
        }

        try {
            Order savedOrder = orderService.placeOrder(principal.getUserId(), cart, checkoutRequest);
            cartService.clear(session);
            redirectAttributes.addFlashAttribute("newOrderId", savedOrder.getOrderId());
            if (!"COD".equalsIgnoreCase(savedOrder.getPaymentMethod())) {
                return "redirect:/payment/" + savedOrder.getOrderId();
            }
            return "redirect:/orders?msg=order_success";
        } catch (EmptyCartException e) {
            return "redirect:/cart?warn=empty_checkout";
        } catch (OrderBusinessException e) {
            ShoppingCart refreshedCart = cartService.syncCartWithDatabase(session);
            populateCheckoutViewModel(model, refreshedCart, session);
            model.addAttribute("errorMessage", e.getMessage());
            return "checkout";
        }
    }

    private void populateCheckoutViewModel(Model model, ShoppingCart cart, HttpSession session) {
        model.addAttribute("checkoutToken", issueCheckoutToken(session));
        model.addAttribute("cart", cart);
        model.addAttribute("cartSyncNotices", cartService.consumeSyncNotices(session));
        model.addAttribute("shippingFee", orderService.calculateShippingFee(cart.getTotalAmount()));
        model.addAttribute("freeshipThreshold", OrderService.FREE_SHIPPING_THRESHOLD);
        model.addAttribute("publicVouchers", voucherService.getPublicVouchers());
        model.addAttribute("pageTitle", "Thanh toán đơn hàng - SIMMEN");
    }

    private String issueCheckoutToken(HttpSession session) {
        String token = UUID.randomUUID().toString();
        Object mutex = WebUtils.getSessionMutex(session);
        synchronized (mutex) {
            session.setAttribute(CHECKOUT_TOKEN_SESSION_KEY, token);
        }
        return token;
    }

    private boolean consumeCheckoutToken(HttpSession session, String submittedToken) {
        if (submittedToken == null || submittedToken.isBlank()) {
            return false;
        }
        Object mutex = WebUtils.getSessionMutex(session);
        synchronized (mutex) {
            Object expected = session.getAttribute(CHECKOUT_TOKEN_SESSION_KEY);
            if (expected instanceof String stored && !stored.isBlank() && stored.equals(submittedToken)) {
                session.removeAttribute(CHECKOUT_TOKEN_SESSION_KEY);
                return true;
            }
            return false;
        }
    }
}
