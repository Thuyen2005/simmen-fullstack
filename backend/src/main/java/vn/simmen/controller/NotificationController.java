package vn.simmen.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.NotificationService;
import vn.simmen.util.PaginationUtils;

@Controller
public class NotificationController {

    private static final int NOTIFICATION_PAGE_SIZE = 12;

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/notifications")
    public String listNotifications(
            @AuthenticationPrincipal SimmenUserDetails principal,
            @RequestParam(name = "tab", defaultValue = "all") String tab,
            @RequestParam(name = "page", required = false) String page,
            Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        boolean unreadOnly = "unread".equalsIgnoreCase(tab);
        Page<vn.simmen.entity.Notification> notificationPage = notificationService
                .getUserNotifications(principal.getUserId(), unreadOnly, PaginationUtils.parsePage(page), NOTIFICATION_PAGE_SIZE);
        model.addAttribute("notificationPage", notificationPage);
        model.addAttribute("notifications", notificationPage.getContent());
        model.addAttribute("unreadOnly", unreadOnly);
        model.addAttribute("unreadCount", notificationService.getUnreadCount(principal.getUserId()));
        model.addAttribute("currentPage", notificationPage.getNumber() + 1);
        model.addAttribute("totalPages", Math.max(1, notificationPage.getTotalPages()));
        model.addAttribute("pageTitle", "Thông báo của tôi - SIMMEN");
        return "notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String markSingleRead(@PathVariable("id") Integer id,
                                 @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        notificationService.markAsRead(id, principal.getUserId());
        return "redirect:/notifications?msg=marked_read";
    }

    @PostMapping("/notifications/read-all")
    public String markAllRead(@AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        notificationService.markAllAsRead(principal.getUserId());
        return "redirect:/notifications?msg=all_read";
    }
}
