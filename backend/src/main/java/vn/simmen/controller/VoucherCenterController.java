package vn.simmen.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import vn.simmen.entity.User;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.LoyaltyService;
import vn.simmen.service.UserService;
import vn.simmen.service.VoucherService;

@Controller
public class VoucherCenterController {

    private final VoucherService voucherService;
    private final UserService userService;

    public VoucherCenterController(VoucherService voucherService, UserService userService) {
        this.voucherService = voucherService;
        this.userService = userService;
    }

    @GetMapping("/vouchers")
    public String listVouchers(@AuthenticationPrincipal SimmenUserDetails principal, Model model) {
        int points = 0;
        if (principal != null) {
            User user = userService.findById(principal.getUserId()).orElse(null);
            if (user != null) {
                points = user.getLoyaltyPoints();
            }
        }
        model.addAttribute("vouchers", voucherService.getPublicVouchers());
        model.addAttribute("loyaltyPoints", points);
        model.addAttribute("redeemCost", LoyaltyService.POINTS_TO_REDEEM_VOUCHER);
        model.addAttribute("pageTitle", "Kho Voucher - SIMMEN");
        return "vouchers";
    }
}
