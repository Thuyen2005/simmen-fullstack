package vn.simmen.controller;

import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import vn.simmen.entity.Category;
import vn.simmen.entity.Product;
import vn.simmen.service.CategoryService;
import vn.simmen.service.ProductService;
import vn.simmen.util.PaginationUtils;

@Controller
public class ProductController {

    private static final int PAGE_SIZE = 8;

    private final ProductService productService;
    private final CategoryService categoryService;

    public ProductController(ProductService productService, CategoryService categoryService) {
        this.productService = productService;
        this.categoryService = categoryService;
    }

    @GetMapping("/products")
    public String listProducts(
            @RequestParam(name = "cid", required = false) String cidParam,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "minPrice", required = false) String minPriceParam,
            @RequestParam(name = "maxPrice", required = false) String maxPriceParam,
            @RequestParam(name = "size", required = false) String sizeParam,
            @RequestParam(name = "sort", required = false, defaultValue = "newest") String sort,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            Model model) {

        Integer selectedCid = PaginationUtils.parsePositiveInt(cidParam);
        Long minPrice = PaginationUtils.parseNonNegativeLong(minPriceParam);
        Long maxPrice = PaginationUtils.parseNonNegativeLong(maxPriceParam);
        if (minPrice != null && maxPrice != null && maxPrice < minPrice) {
            maxPrice = null;
        }
        String selectedSize = parseSize(sizeParam);
        int requestedPage = PaginationUtils.parsePage(pageParam);
        String safeSort = ("price_asc".equals(sort) || "price_desc".equals(sort)) ? sort : "newest";
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);

        Page<Product> productPage = productService.searchProducts(
                selectedCid, cleanKeyword, minPrice, maxPrice, selectedSize, safeSort, requestedPage, PAGE_SIZE);

        Category currentCategory = (selectedCid != null)
                ? categoryService.getCategoryById(selectedCid).orElse(null)
                : null;

        int totalPages = Math.max(1, productPage.getTotalPages());
        int currentPage = productPage.getNumber() + 1;

        model.addAttribute("productPage", productPage);
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("currentCategory", currentCategory);
        model.addAttribute("selectedCid", selectedCid);
        model.addAttribute("keyword", cleanKeyword);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("selectedSize", selectedSize);
        model.addAttribute("availableSizes", productService.getAvailableSizes());
        model.addAttribute("sort", safeSort);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalProducts", productPage.getTotalElements());
        model.addAttribute("pageTitle", currentCategory != null
                ? currentCategory.getCategoryName() + " - SIMMEN"
                : "Sản phẩm - Thời trang nam SIMMEN");

        return "products";
    }

    private String parseSize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        return upper.matches("^[A-Z0-9-]{1,10}$") ? upper : null;
    }
}
