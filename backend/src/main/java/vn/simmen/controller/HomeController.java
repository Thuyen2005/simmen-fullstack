package vn.simmen.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import vn.simmen.service.ProductService;

@Controller
public class HomeController {

    private final ProductService productService;

    public HomeController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model) {
        model.addAttribute("newestProducts", productService.getNewestProducts());
        model.addAttribute("bestSellingProducts", productService.getBestSellingProducts(4));
        model.addAttribute("lcpImage", "/images_simmen/sp21.jpg");
        model.addAttribute("pageTitle", "Trang chủ - Thời trang nam SIMMEN");
        return "home";
    }
}
