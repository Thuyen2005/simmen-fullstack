package vn.simmen.controller;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import vn.simmen.dto.PasswordChangeRequest;
import vn.simmen.dto.ProfileUpdateRequest;
import vn.simmen.dto.RegisterRequest;
import vn.simmen.entity.User;
import vn.simmen.entity.Voucher;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.LoyaltyService;
import vn.simmen.service.OrderService;
import vn.simmen.service.UserService;

@Controller
public class AuthController {

    private final UserService userService;
    private final OrderService orderService;
    private final LoyaltyService loyaltyService;

    public AuthController(UserService userService, OrderService orderService, LoyaltyService loyaltyService) {
        this.userService = userService;
        this.orderService = orderService;
        this.loyaltyService = loyaltyService;
    }

    private boolean isAuthenticated() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        if (isAuthenticated()) {
            return "redirect:/home";
        }
        model.addAttribute("pageTitle", "Đăng nhập - SIMMEN");
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        if (isAuthenticated()) {
            return "redirect:/home";
        }
        if (!model.containsAttribute("registerRequest")) {
            model.addAttribute("registerRequest", new RegisterRequest());
        }
        model.addAttribute("pageTitle", "Đăng ký tài khoản - SIMMEN");
        return "register";
    }

    @PostMapping("/register")
    public String handleRegister(@Valid @ModelAttribute("registerRequest") RegisterRequest req,
                                 BindingResult bindingResult,
                                 Model model) {
        model.addAttribute("pageTitle", "Đăng ký tài khoản - SIMMEN");
        if (bindingResult.hasErrors()) {
            return "register";
        }
        try {
            userService.register(req);
            return "redirect:/login?msg=registered";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "register";
        }
    }

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal SimmenUserDetails principal, Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        User user = userService.findById(principal.getUserId()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        if (!model.containsAttribute("profileUpdateRequest")) {
            ProfileUpdateRequest form = new ProfileUpdateRequest();
            form.setFullName(user.getFullName());
            form.setEmail(user.getEmail());
            form.setPhone(user.getPhone());
            form.setAddress(user.getAddress());
            model.addAttribute("profileUpdateRequest", form);
        }
        if (!model.containsAttribute("passwordChangeRequest")) {
            model.addAttribute("passwordChangeRequest", new PasswordChangeRequest());
        }
        populateProfileContext(user, model);
        return "profile";
    }

    @PostMapping("/profile/loyalty/redeem")
    public String redeemPoints(@AuthenticationPrincipal SimmenUserDetails principal,
                               RedirectAttributes redirectAttributes) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            Voucher voucher = loyaltyService.redeemPointsForVoucher(principal.getUserId());
            redirectAttributes.addFlashAttribute("redeemedVoucherCode", voucher.getCode());
            redirectAttributes.addFlashAttribute("successLoyalty",
                    "Đổi thành công 500 SIMMEN Points lấy mã giảm giá " + voucher.getCode() + " (-50.000đ)!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorLoyalty", ex.getMessage());
        }
        return "redirect:/profile";
    }

    @PostMapping("/profile/info")
    public String updateProfile(@AuthenticationPrincipal SimmenUserDetails principal,
                                @Valid @ModelAttribute("profileUpdateRequest") ProfileUpdateRequest req,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        if (bindingResult.hasErrors()) {
            User user = userService.findById(principal.getUserId()).orElse(null);
            if (user == null) {
                return "redirect:/login";
            }
            model.addAttribute("passwordChangeRequest", new PasswordChangeRequest());
            populateProfileContext(user, model);
            return "profile";
        }
        try {
            userService.updateProfile(principal.getUserId(), req);
            if (req.getFullName() != null && !req.getFullName().isBlank()) {
                principal.setFullName(req.getFullName().trim());
            }
            redirectAttributes.addFlashAttribute("successInfo", "Cập nhật thông tin cá nhân thành công!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorInfo", ex.getMessage());
            redirectAttributes.addFlashAttribute("profileUpdateRequest", req);
        }
        return "redirect:/profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@AuthenticationPrincipal SimmenUserDetails principal,
                                 @Valid @ModelAttribute("passwordChangeRequest") PasswordChangeRequest req,
                                 BindingResult bindingResult,
                                 HttpServletRequest request,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        if (bindingResult.hasErrors()) {
            User user = userService.findById(principal.getUserId()).orElse(null);
            if (user == null) {
                return "redirect:/login";
            }
            ProfileUpdateRequest infoForm = new ProfileUpdateRequest();
            infoForm.setFullName(user.getFullName());
            infoForm.setEmail(user.getEmail());
            infoForm.setPhone(user.getPhone());
            infoForm.setAddress(user.getAddress());
            model.addAttribute("profileUpdateRequest", infoForm);
            populateProfileContext(user, model);
            return "profile";
        }
        try {
            HttpSession session = request.getSession(false);
            String currentSessionId = session != null ? session.getId() : null;
            userService.changePassword(principal.getUserId(), req, currentSessionId);
            redirectAttributes.addFlashAttribute("successPass", "Đổi mật khẩu thành công!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorPass", ex.getMessage());
        }
        return "redirect:/profile";
    }

    private void populateProfileContext(User user, Model model) {
        model.addAttribute("profileUser", user);
        model.addAttribute("orderCounts", orderService.getCustomerOrderStatusCounts(user.getUserId()));
        model.addAttribute("loyaltyHistory", loyaltyService.getHistory(user.getUserId()));
        model.addAttribute("redeemCost", LoyaltyService.POINTS_TO_REDEEM_VOUCHER);
        model.addAttribute("pageTitle", "Hồ sơ cá nhân - SIMMEN");
    }
}
