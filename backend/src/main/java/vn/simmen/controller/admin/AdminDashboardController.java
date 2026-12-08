package vn.simmen.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import vn.simmen.service.StatsService;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private final StatsService statsService;

    public AdminDashboardController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping({ "", "/", "/dashboard" })
    public String dashboard(Model model) {
        model.addAttribute("stats", statsService.getDashboardStats());
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("pageTitle", "Admin Dashboard - SIMMEN");
        return "admin/dashboard";
    }
}
