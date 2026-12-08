package vn.simmen.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;
import vn.simmen.model.ShoppingCart;
import vn.simmen.service.CartService;
import vn.simmen.service.CartService.CartResult;
import vn.simmen.service.OrderService;
import vn.simmen.util.PaginationUtils;

@Controller
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;
    private final OrderService orderService;

    public CartController(CartService cartService, OrderService orderService) {
        this.cartService = cartService;
        this.orderService = orderService;
    }

    @GetMapping
    public String viewCart(HttpSession session, Model model) {
        ShoppingCart cart = cartService.syncCartWithDatabase(session);
        long subtotal = cart.getTotalAmount();
        OrderService.ShippingSummary shipping = orderService.calculateShippingSummary(subtotal);
        model.addAttribute("cart", cart);
        model.addAttribute("cartSyncNotices", cartService.consumeSyncNotices(session));
        model.addAttribute("shippingFee", shipping.shippingFee());
        model.addAttribute("remainingForFreeship", shipping.remainingForFreeship());
        model.addAttribute("freeshipPercent", shipping.freeshipPercent());
        model.addAttribute("estimatedTotal", subtotal + shipping.shippingFee());
        model.addAttribute("pageTitle", "Giỏ hàng - SIMMEN");
        return "cart";
    }

    @PostMapping("/add")
    public String addToCart(
            @RequestParam(name = "productId", required = false) String productIdRaw,
            @RequestParam(name = "variantId", required = false) String variantIdRaw,
            @RequestParam(name = "size", required = false) String size,
            @RequestParam(name = "quantity", required = false, defaultValue = "1") String quantityRaw,
            @RequestParam(name = "buyNow", required = false) String buyNow,
            HttpSession session) {
        Integer productId = PaginationUtils.parsePositiveInt(productIdRaw);
        Integer variantId = PaginationUtils.parsePositiveInt(variantIdRaw);
        Integer qty = PaginationUtils.parsePositiveInt(quantityRaw);
        if (productId == null || qty == null) {
            return "redirect:/cart?warn=invalid_qty";
        }

        CartResult result = cartService.addItem(session, productId, variantId, size, qty);
        if (result == CartResult.OUT_OF_STOCK) {
            return "redirect:/cart?warn=out_of_stock";
        }
        if ("1".equals(buyNow)) {
            if (result == CartResult.CAPPED_TO_STOCK) {
                return "redirect:/checkout?warn=stock_capped";
            }
            return "redirect:/checkout";
        }
        if (result == CartResult.CAPPED_TO_STOCK) {
            return "redirect:/cart?warn=stock_capped";
        }
        return "redirect:/cart?msg=added";
    }

    @PostMapping("/update")
    public String updateQuantity(
            @RequestParam(name = "key", required = false) String key,
            @RequestParam(name = "quantity", required = false) String quantityRaw,
            HttpSession session) {
        int newQty;
        try {
            newQty = Integer.parseInt(quantityRaw != null ? quantityRaw.trim() : "");
        } catch (NumberFormatException e) {
            return "redirect:/cart?warn=invalid_qty";
        }

        CartResult result = cartService.updateQuantity(session, key, newQty);
        if (result == CartResult.CAPPED_TO_STOCK) {
            return "redirect:/cart?warn=stock_capped";
        }
        if (result == CartResult.OUT_OF_STOCK) {
            return "redirect:/cart?warn=out_of_stock";
        }
        if (result == CartResult.REMOVED) {
            return "redirect:/cart?msg=removed";
        }
        return "redirect:/cart?msg=updated";
    }

    @PostMapping("/remove")
    public String removeItem(@RequestParam(name = "key", required = false) String key, HttpSession session) {
        cartService.removeItem(session, key);
        return "redirect:/cart?msg=removed";
    }

    @PostMapping("/remove-selected")
    public String removeSelected(@RequestParam(name = "selectedKeys", required = false) List<String> selectedKeys,
                                 HttpSession session) {
        cartService.removeSelected(session, selectedKeys);
        return "redirect:/cart?msg=removed";
    }

    @PostMapping("/clear")
    public String clearCart(HttpSession session) {
        cartService.clear(session);
        return "redirect:/cart?msg=cleared";
    }
}
