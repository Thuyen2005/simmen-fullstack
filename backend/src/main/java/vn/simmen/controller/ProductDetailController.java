package vn.simmen.controller;

import java.util.Optional;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import vn.simmen.dto.ReviewForm;
import vn.simmen.entity.Product;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.AppBaseUrlResolver;
import vn.simmen.service.ProductService;
import vn.simmen.service.ReviewService;
import vn.simmen.util.PaginationUtils;
import vn.simmen.util.WebAssetUtils;

@Controller
public class ProductDetailController {

    private static final int REVIEW_PAGE_SIZE = 6;

    private final ProductService productService;
    private final ReviewService reviewService;
    private final AppBaseUrlResolver appBaseUrlResolver;

    public ProductDetailController(ProductService productService,
                                   ReviewService reviewService,
                                   AppBaseUrlResolver appBaseUrlResolver) {
        this.productService = productService;
        this.reviewService = reviewService;
        this.appBaseUrlResolver = appBaseUrlResolver;
    }

    @GetMapping("/product-detail/{id}")
    public String detail(@PathVariable("id") Integer id,
                         @RequestParam(name = "reviewPage", required = false) String reviewPage,
                         @RequestParam(name = "msg", required = false) String msg,
                         @RequestParam(name = "error", required = false) String error,
                         HttpServletRequest request,
                         Model model) {
        Optional<Product> opt = productService.getActiveProductById(id);
        if (opt.isEmpty()) {
            return "redirect:/products?error=not_found";
        }

        int parsedReviewPage = PaginationUtils.parsePage(reviewPage);
        Product product = opt.get();
        String desc = (product.getDescription() != null && !product.getDescription().isBlank())
                ? product.getDescription().trim()
                : product.getProductName() + " — Thời trang nam cao cấp SIMMEN.";
        var variants = productService.getActiveVariants(product.getProductId());
        var selectedVariant = variants.stream()
                .filter(v -> v.getStock() != null && v.getStock() > 0)
                .findFirst()
                .orElse(variants.isEmpty() ? null : variants.get(0));
        long distinctColors = variants.stream()
                .map(v -> v.getColorName() != null ? v.getColorName().trim().toLowerCase() : "")
                .distinct()
                .count();
        model.addAttribute("product", product);
        model.addAttribute("variants", variants);
        model.addAttribute("selectedVariant", selectedVariant);
        model.addAttribute("hasMultipleColors", distinctColors > 1);
        model.addAttribute("galleryImages", productService.getGalleryImages(product.getProductId()));
        model.addAttribute("relatedProducts", productService.getRelatedProducts(
                product.getCategory().getCategoryId(), product.getProductId()));
        var reviewSummary = reviewService.getProductReviews(product.getProductId(), parsedReviewPage, REVIEW_PAGE_SIZE);
        model.addAttribute("reviewSummary", reviewSummary);
        model.addAttribute("reviewCurrentPage", reviewSummary.currentPage());
        model.addAttribute("reviewTotalPages", reviewSummary.totalPages());
        model.addAttribute("activeReviewsTab",
                parsedReviewPage > 1 || "review_added".equals(msg) || "review_invalid".equals(error));
        String baseUrl = appBaseUrlResolver.resolve(request);
        String absoluteProductUrl = baseUrl + "/product-detail/" + product.getProductId();
        String absoluteImageUrl = WebAssetUtils.toAbsoluteAssetUrl(baseUrl, product.getImage());

        model.addAttribute("pageTitle", product.getProductName() + " - SIMMEN");
        model.addAttribute("metaDescription", desc);
        model.addAttribute("ogType", "product");
        model.addAttribute("canonicalUrl", absoluteProductUrl);
        model.addAttribute("ogUrl", absoluteProductUrl);
        model.addAttribute("ogImage", absoluteImageUrl);
        model.addAttribute("lcpImage", WebAssetUtils.resolveAssetSrc(product.getImage()));
        model.addAttribute("productJsonLd", buildProductJsonLd(product, desc, absoluteProductUrl, absoluteImageUrl));
        return "product-detail";
    }

    private String buildProductJsonLd(Product product, String desc, String productUrl, String imageUrl) {
        String availability = (product.getStock() != null && product.getStock() > 0)
                ? "https://schema.org/InStock"
                : "https://schema.org/OutOfStock";
        return "{"
                + "\"@context\":\"https://schema.org\","
                + "\"@type\":\"Product\","
                + "\"name\":" + toJsonString(product.getProductName()) + ","
                + "\"url\":" + toJsonString(productUrl) + ","
                + "\"image\":" + toJsonString(imageUrl) + ","
                + "\"description\":" + toJsonString(desc) + ","
                + "\"brand\":{\"@type\":\"Brand\",\"name\":\"SIMMEN\"},"
                + "\"offers\":{"
                + "\"@type\":\"Offer\","
                + "\"priceCurrency\":\"VND\","
                + "\"price\":" + (product.getPrice() != null ? product.getPrice() : 0L) + ","
                + "\"availability\":" + toJsonString(availability)
                + "}"
                + "}";
    }

    private String toJsonString(String raw) {
        if (raw == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder(raw.length() + 8);
        sb.append('"');
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<' -> sb.append("\\u003C");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    @PostMapping("/product-detail/{id}/reviews")
    public String submitReview(
            @PathVariable("id") Integer id,
            @Valid @ModelAttribute ReviewForm reviewForm,
            BindingResult bindingResult,
            @AuthenticationPrincipal SimmenUserDetails principal,
            RedirectAttributes redirectAttributes) {
        if (principal == null) {
            return "redirect:/login";
        }
        if (bindingResult.hasErrors()) {
            String msg = bindingResult.getFieldErrors().stream()
                    .findFirst()
                    .map(err -> err.getDefaultMessage() != null && !err.getDefaultMessage().isBlank()
                            ? err.getDefaultMessage()
                            : "Vui lòng nhập nội dung đánh giá hợp lệ (1–500 ký tự).")
                    .orElse("Vui lòng nhập nội dung đánh giá hợp lệ (1–500 ký tự).");
            redirectAttributes.addFlashAttribute("reviewErrorMessage", msg);
            return "redirect:/product-detail/" + id + "?error=review_invalid#reviews-tab-anchor";
        }
        try {
            reviewService.submitReview(id, principal.getUserId(), reviewForm.getRating(), reviewForm.getComment());
            return "redirect:/product-detail/" + id + "?msg=review_added#reviews-tab-anchor";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("reviewErrorMessage", e.getMessage());
            return "redirect:/product-detail/" + id + "?error=review_invalid#reviews-tab-anchor";
        }
    }
}
