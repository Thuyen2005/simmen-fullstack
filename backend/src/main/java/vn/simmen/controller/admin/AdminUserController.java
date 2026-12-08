package vn.simmen.controller.admin;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.simmen.dto.AdminUserView;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.UserService;
import vn.simmen.service.UserService.UserNotFoundException;
import vn.simmen.util.PaginationUtils;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private static final int ADMIN_USER_PAGE_SIZE = 10;

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String listUsers(@RequestParam(name = "keyword", required = false) String keyword,
                            @RequestParam(name = "page", required = false) String page,
                            @AuthenticationPrincipal SimmenUserDetails principal,
                            Model model) {
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);
        Page<AdminUserView> userPage = userService.searchUsersForAdmin(
                cleanKeyword, PaginationUtils.parsePage(page), ADMIN_USER_PAGE_SIZE);
        model.addAttribute("users", userPage.getContent());
        model.addAttribute("userPage", userPage);
        model.addAttribute("keyword", cleanKeyword);
        model.addAttribute("currentPage", userPage.getNumber() + 1);
        model.addAttribute("totalPages", Math.max(1, userPage.getTotalPages()));
        model.addAttribute("currentAdminId", principal != null ? principal.getUserId() : null);
        model.addAttribute("activeNav", "users");
        model.addAttribute("pageTitle", "Quản lý tài khoản - SIMMEN Admin");
        return "admin/users";
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleUserActive(@PathVariable("id") Integer id,
                                   @AuthenticationPrincipal SimmenUserDetails principal,
                                   RedirectAttributes redirectAttributes) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            userService.toggleUserActive(id, principal.getUserId());
            return "redirect:/admin/users?msg=toggled";
        } catch (UserNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/users?error=not_found";
        } catch (IllegalArgumentException e) {
            if (principal.getUserId().equals(id)) {
                return "redirect:/admin/users?error=self_lock";
            }
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/users?error=last_admin";
        }
    }

    @PostMapping("/{id}/role")
    public String updateUserRole(@PathVariable("id") Integer id,
                                 @RequestParam("role") Integer role,
                                 @AuthenticationPrincipal SimmenUserDetails principal,
                                 RedirectAttributes redirectAttributes) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            userService.updateUserRole(id, role, principal.getUserId());
            return "redirect:/admin/users?msg=role_updated";
        } catch (UserNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/users?error=not_found";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/users?error=invalid_role";
        }
    }
}
