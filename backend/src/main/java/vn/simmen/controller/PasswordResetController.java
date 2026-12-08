package vn.simmen.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpServletRequest;
import vn.simmen.security.SmartBCryptPasswordEncoder;
import vn.simmen.service.AppBaseUrlResolver;
import vn.simmen.service.PasswordResetService;

@Controller
public class PasswordResetController {

    private final PasswordResetService passwordResetService;
    private final AppBaseUrlResolver appBaseUrlResolver;

    public PasswordResetController(PasswordResetService passwordResetService,
                                   AppBaseUrlResolver appBaseUrlResolver) {
        this.passwordResetService = passwordResetService;
        this.appBaseUrlResolver = appBaseUrlResolver;
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordForm(Model model) {
        model.addAttribute("pageTitle", "Quên mật khẩu - SIMMEN");
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String handleForgotPassword(@RequestParam("email") String email,
                                       HttpServletRequest request,
                                       Model model) {
        String safeEmail = email != null ? email.trim() : "";
        if (safeEmail.length() > PasswordResetService.MAX_EMAIL_LENGTH) {
            safeEmail = safeEmail.substring(0, PasswordResetService.MAX_EMAIL_LENGTH);
        }
        String baseUrl = appBaseUrlResolver.resolve(request);
        passwordResetService.requestPasswordReset(safeEmail, baseUrl);
        model.addAttribute("submitted", true);
        model.addAttribute("pageTitle", "Quên mật khẩu - SIMMEN");
        return "forgot-password";
    }

    @GetMapping("/reset-password")
    public String resetPasswordForm(@RequestParam(name = "token", required = false) String token,
                                      Model model) {
        model.addAttribute("pageTitle", "Đặt lại mật khẩu - SIMMEN");
        model.addAttribute("token", token);
        model.addAttribute("tokenValid", passwordResetService.isTokenValid(token));
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String handleResetPassword(@RequestParam("token") String token,
                                      @RequestParam("newPassword") String newPassword,
                                      @RequestParam("confirmPassword") String confirmPassword,
                                      Model model) {
        model.addAttribute("pageTitle", "Đặt lại mật khẩu - SIMMEN");
        model.addAttribute("token", token);

        if (newPassword == null || newPassword.length() < 6
                || newPassword.length() > PasswordResetService.MAX_PASSWORD_LENGTH) {
            model.addAttribute("tokenValid", passwordResetService.isTokenValid(token));
            model.addAttribute("errorMsg", "Mật khẩu mới phải từ 6 đến 64 ký tự.");
            return "reset-password";
        }
        if (SmartBCryptPasswordEncoder.exceedsBcryptLimit(newPassword)) {
            model.addAttribute("tokenValid", passwordResetService.isTokenValid(token));
            model.addAttribute("errorMsg", "Mật khẩu mới không được vượt quá 72 byte UTF-8.");
            return "reset-password";
        }
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("tokenValid", passwordResetService.isTokenValid(token));
            model.addAttribute("errorMsg", "Xác nhận mật khẩu không khớp.");
            return "reset-password";
        }
        boolean success = passwordResetService.resetPassword(token, newPassword);
        if (!success) {
            model.addAttribute("tokenValid", false);
            return "reset-password";
        }
        return "redirect:/login?msg=password_reset";
    }
}
