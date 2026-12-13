package vn.simmen.api.v1;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.api.v1.dto.CategoryDto;
import vn.simmen.api.v1.dto.CreateReviewRequest;
import vn.simmen.api.v1.dto.HomeCatalogResponse;
import vn.simmen.api.v1.dto.ProductCatalogResponse;
import vn.simmen.api.v1.dto.ProductDetailResponse;
import vn.simmen.api.v1.dto.ProductImageDto;
import vn.simmen.api.v1.dto.ProductQuickViewDto;
import vn.simmen.api.v1.dto.ProductReviewDto;
import vn.simmen.api.v1.dto.ProductSuggestDto;
import vn.simmen.api.v1.dto.ProductSummaryDto;
import vn.simmen.api.v1.dto.ProductVariantDto;
import vn.simmen.api.v1.dto.PublicVoucherDto;
import vn.simmen.api.v1.dto.RatingStatsDto;
import vn.simmen.api.v1.dto.StockAlertRequest;
import vn.simmen.api.v1.dto.StockAlertResponse;
import vn.simmen.entity.Product;
import vn.simmen.entity.ProductReview;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.CategoryService;
import vn.simmen.service.OrderService;
import vn.simmen.service.ProductService;
import vn.simmen.service.ReviewService;
import vn.simmen.service.StockAlertService;
import vn.simmen.service.VoucherService;
import vn.simmen.util.PaginationUtils;
import vn.simmen.util.WebAssetUtils;

@RestController
@RequestMapping("/api/v1")
public class V1CatalogController {

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 48;
    private static final int DEFAULT_REVIEW_SIZE = 6;
    private static final int MAX_REVIEW_SIZE = 30;
    private static final int MAX_SUGGEST_QUERY_LENGTH = 100;

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ReviewService reviewService;
    private final VoucherService voucherService;
    private final StockAlertService stockAlertService;

    public V1CatalogController(ProductService productService,
                               CategoryService categoryService,
                               ReviewService reviewService,
                               VoucherService voucherService,
                               StockAlertService stockAlertService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.reviewService = reviewService;
        this.voucherService = voucherService;
        this.stockAlertService = stockAlertService;
    }

    @GetMapping("/home")
    public ResponseEntity<ApiResponse<HomeCatalogResponse>> getHomeCatalog() {
        List<ProductSummaryDto> newest = productService.getNewestProducts().stream()
                .map(ProductSummaryDto::from)
                .toList();
        List<ProductSummaryDto> bestSelling = productService.getBestSellingProducts(8).stream()
                .map(ProductSummaryDto::from)
                .toList();
        List<ProductSummaryDto> featured = buildFeaturedList(bestSelling, newest);
        List<CategoryDto> categories = buildCategoryDtos();
        List<PublicVoucherDto> activeVouchers = voucherService.getPublicVouchers().stream()
                .map(PublicVoucherDto::from)
                .toList();

        HomeCatalogResponse payload = new HomeCatalogResponse(
                featured,
                newest,
                bestSelling,
                categories,
                activeVouchers,
                OrderService.FREE_SHIPPING_THRESHOLD);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic())
                .body(ApiResponse.ok(payload));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<CategoryDto>>> getCategories() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(120)).cachePublic())
                .body(ApiResponse.ok(buildCategoryDtos()));
    }

    @GetMapping("/products")
    public ResponseEntity<ApiResponse<ProductCatalogResponse>> searchProducts(
            @RequestParam(name = "categoryId", required = false) String categoryIdParam,
            @RequestParam(name = "cid", required = false) String cidParam,
            @RequestParam(name = "q", required = false) String qParam,
            @RequestParam(name = "keyword", required = false) String keywordParam,
            @RequestParam(name = "minPrice", required = false) String minPriceParam,
            @RequestParam(name = "maxPrice", required = false) String maxPriceParam,
            @RequestParam(name = "size", required = false) String sizeParam,
            @RequestParam(name = "sort", required = false, defaultValue = "newest") String sort,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {

        Integer selectedCid = PaginationUtils.parsePositiveInt(
                categoryIdParam != null && !categoryIdParam.isBlank() ? categoryIdParam : cidParam);
        String rawQuery = (qParam != null && !qParam.isBlank()) ? qParam : keywordParam;
        String cleanKeyword = PaginationUtils.clampKeyword(rawQuery, 100);

        Long minPrice = PaginationUtils.parseNonNegativeLong(minPriceParam);
        Long maxPrice = PaginationUtils.parseNonNegativeLong(maxPriceParam);
        if (minPrice != null && maxPrice != null && maxPrice < minPrice) {
            maxPrice = null;
        }
        String selectedSize = parseSize(sizeParam);
        String safeSort = ("price_asc".equals(sort) || "price_desc".equals(sort)) ? sort : "newest";
        int requestedPage = PaginationUtils.parsePage(pageParam);
        int requestedSize = parseClampedSize(pageSizeParam, DEFAULT_PAGE_SIZE, MAX_PAGE_SIZE);

        Page<Product> productPage = productService.searchProducts(
                selectedCid, cleanKeyword, minPrice, maxPrice, selectedSize, safeSort, requestedPage, requestedSize);

        PageResponse<ProductSummaryDto> pagedProducts = PageResponse.from(productPage, ProductSummaryDto::from);
        ProductCatalogResponse payload = new ProductCatalogResponse(pagedProducts, productService.getAvailableSizes());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(30)).cachePublic())
                .body(ApiResponse.ok(payload));
    }

    @GetMapping("/products/suggest")
    public ResponseEntity<ApiResponse<List<ProductSuggestDto>>> suggestProducts(
            @RequestParam(name = "q", required = false) String query) {
        CacheControl cache = CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic();
        String trimmed = PaginationUtils.clampKeyword(query, MAX_SUGGEST_QUERY_LENGTH);
        if (trimmed.isEmpty()) {
            return ResponseEntity.ok().cacheControl(cache).body(ApiResponse.ok(List.of()));
        }
        List<ProductSuggestDto> results = productService.searchProducts(null, trimmed, "newest", 1, 6)
                .getContent()
                .stream()
                .map(ProductSuggestDto::from)
                .toList();
        return ResponseEntity.ok().cacheControl(cache).body(ApiResponse.ok(results));
    }

    @GetMapping("/products/{id}/quick-view")
    public ResponseEntity<ApiResponse<ProductQuickViewDto>> getProductQuickView(
            @PathVariable("id") Integer id) {
        Product product = productService.getActiveProductById(id)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy sản phẩm với mã #" + id + "."));
        List<ProductVariantDto> variants = productService.getActiveVariants(product.getProductId()).stream()
                .map(v -> ProductVariantDto.from(v, product))
                .toList();
        ProductQuickViewDto dto = ProductQuickViewDto.from(product, variants);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic())
                .body(ApiResponse.ok(dto));
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getProductDetail(
            @PathVariable("id") Integer id,
            @RequestParam(name = "rating", required = false) String ratingParam,
            @RequestParam(name = "reviewPage", required = false, defaultValue = "1") String reviewPageParam,
            @RequestParam(name = "reviewSize", required = false) String reviewSizeParam) {

        Product product = productService.getActiveProductById(id)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy sản phẩm với mã #" + id + "."));

        Integer ratingFilter = parseRatingFilter(ratingParam);
        int parsedReviewPage = PaginationUtils.parsePage(reviewPageParam);
        int parsedReviewSize = parseClampedSize(reviewSizeParam, DEFAULT_REVIEW_SIZE, MAX_REVIEW_SIZE);

        List<ProductVariantDto> variants = productService.getActiveVariants(product.getProductId()).stream()
                .map(v -> ProductVariantDto.from(v, product))
                .toList();

        List<ProductImageDto> galleryImages = productService.getGalleryImages(product.getProductId()).stream()
                .map(img -> ProductImageDto.from(img, product.getProductName()))
                .toList();
        if (galleryImages.isEmpty()) {
            galleryImages = List.of(new ProductImageDto(
                    null,
                    WebAssetUtils.resolveAssetSrc(product.getImage()),
                    product.getProductName(),
                    0,
                    true));
        }

        ReviewService.FilteredReviewSummary reviewSummary = reviewService.getProductReviewsByRating(
                product.getProductId(), ratingFilter, parsedReviewPage, parsedReviewSize);
        Map<Integer, Long> starCounts = reviewService.getRatingBreakdown(product.getProductId());
        RatingStatsDto ratingStats = new RatingStatsDto(
                reviewSummary.averageRating(),
                reviewSummary.totalReviews(),
                starCounts);

        List<Integer> reviewerUserIds = reviewSummary.reviews().stream()
                .map(r -> r.getUser() != null ? r.getUser().getUserId() : null)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Set<Integer> verifiedBuyerIds = reviewService.findVerifiedBuyerUserIds(
                product.getProductId(), reviewerUserIds);

        List<ProductReviewDto> reviewItems = reviewSummary.reviews().stream()
                .map(r -> {
                    Integer uid = r.getUser() != null ? r.getUser().getUserId() : null;
                    boolean verified = uid != null && verifiedBuyerIds.contains(uid);
                    return ProductReviewDto.from(r, verified);
                })
                .toList();
        PageResponse<ProductReviewDto> pagedReviews = new PageResponse<>(
                reviewItems,
                reviewSummary.currentPage(),
                parsedReviewSize,
                reviewSummary.filteredTotal(),
                reviewSummary.totalPages(),
                reviewSummary.filteredTotal() > 0 && reviewSummary.currentPage() < reviewSummary.totalPages(),
                reviewSummary.currentPage() > 1);

        Integer catId = product.getCategory() != null ? product.getCategory().getCategoryId() : null;
        List<ProductSummaryDto> relatedProducts = productService.getRelatedProducts(catId, product.getProductId())
                .stream()
                .map(ProductSummaryDto::from)
                .toList();

        int stockVal = product.getStock() != null ? product.getStock() : 0;
        ProductDetailResponse payload = new ProductDetailResponse(
                product.getProductId(),
                product.getProductName(),
                product.getPrice(),
                stockVal,
                product.getSizes(),
                WebAssetUtils.resolveAssetSrc(product.getImage()),
                product.getDescription(),
                catId,
                product.getCategory() != null ? product.getCategory().getCategoryName() : "",
                stockVal > 0 && Boolean.TRUE.equals(product.getActive()),
                product.getCreatedAt(),
                variants,
                galleryImages,
                ratingStats,
                pagedReviews,
                relatedProducts);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(30)).cachePublic())
                .body(ApiResponse.ok(payload));
    }

    @PostMapping("/products/{id}/reviews")
    public ResponseEntity<ApiResponse<ProductReviewDto>> createProductReview(
            @PathVariable("id") Integer id,
            @Valid @RequestBody CreateReviewRequest request,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        productService.getActiveProductById(id)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy sản phẩm với mã #" + id + "."));

        ProductReview saved = reviewService.submitReview(
                id, principal.getUserId(), request.rating(), request.comment());
        String authorName = principal.getFullName() != null && !principal.getFullName().isBlank()
                ? principal.getFullName()
                : principal.getUsername();
        boolean verified = reviewService.isVerifiedBuyer(id, principal.getUserId());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Cảm ơn bạn đã gửi đánh giá sản phẩm.",
                        ProductReviewDto.fromSubmitted(saved, authorName, verified)));
    }

    @PostMapping("/products/{id}/stock-alerts")
    public ResponseEntity<ApiResponse<StockAlertResponse>> subscribeStockAlert(
            @PathVariable("id") Integer id,
            @Valid @RequestBody StockAlertRequest request,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        Integer userId = principal != null ? principal.getUserId() : null;
        StockAlertResponse dto = stockAlertService.subscribe(id, request, userId);
        HttpStatus status = dto.alreadySubscribed() ? HttpStatus.OK : HttpStatus.CREATED;
        String msg = dto.alreadySubscribed()
                ? "Email của bạn đã nằm trong danh sách chờ thông báo cho phiên bản này."
                : "SIMMEN đã ghi nhận yêu cầu. Chúng tôi sẽ báo ngay khi có lại hàng.";
        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, dto));
    }

    private List<ProductSummaryDto> buildFeaturedList(List<ProductSummaryDto> bestSelling,
                                                      List<ProductSummaryDto> newest) {
        List<ProductSummaryDto> featured = new ArrayList<>();
        Set<Integer> seen = new LinkedHashSet<>();
        for (ProductSummaryDto item : bestSelling) {
            if (seen.add(item.productId())) {
                featured.add(item);
            }
            if (featured.size() == 4) {
                return List.copyOf(featured);
            }
        }
        for (ProductSummaryDto item : newest) {
            if (seen.add(item.productId())) {
                featured.add(item);
            }
            if (featured.size() == 4) {
                break;
            }
        }
        return List.copyOf(featured);
    }

    private List<CategoryDto> buildCategoryDtos() {
        Map<Integer, Long> counts = categoryService.getProductCountsByCategory();
        Map<Integer, String> covers = productService.getCategoryCoverImages();
        String fallbackCover = WebAssetUtils.resolveAssetSrc(null);
        return categoryService.getAllCategories().stream()
                .map(c -> new CategoryDto(
                        c.getCategoryId(),
                        c.getCategoryName(),
                        c.getDescription(),
                        counts.getOrDefault(c.getCategoryId(), 0L),
                        covers.getOrDefault(c.getCategoryId(), fallbackCover)))
                .toList();
    }

    private String parseSize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        return upper.matches("^[A-Z0-9-]{1,10}$") ? upper : null;
    }

    private int parseClampedSize(String raw, int defaultSize, int maxSize) {
        Integer parsed = PaginationUtils.parsePositiveInt(raw);
        if (parsed == null) {
            return defaultSize;
        }
        return Math.max(1, Math.min(parsed, maxSize));
    }

    private Integer parseRatingFilter(String raw) {
        Integer parsed = PaginationUtils.parsePositiveInt(raw);
        if (parsed == null || parsed < 1 || parsed > 5) {
            return null;
        }
        return parsed;
    }
}
