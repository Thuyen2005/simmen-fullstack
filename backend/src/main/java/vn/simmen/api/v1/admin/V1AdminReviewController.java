package vn.simmen.api.v1.admin;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import vn.simmen.api.v1.admin.dto.AdminReviewDto;
import vn.simmen.api.v1.admin.dto.AdminReviewVisibilityRequest;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.entity.ProductReview;
import vn.simmen.repository.OrderDetailRepository;
import vn.simmen.service.ReviewService;
import vn.simmen.util.PaginationUtils;

@RestController
@RequestMapping("/api/v1/admin/reviews")
public class V1AdminReviewController {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final ReviewService reviewService;
    private final OrderDetailRepository orderDetailRepository;

    public V1AdminReviewController(ReviewService reviewService,
                                   OrderDetailRepository orderDetailRepository) {
        this.reviewService = reviewService;
        this.orderDetailRepository = orderDetailRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AdminReviewDto>>> listReviews(
            @RequestParam(name = "visibility", required = false, defaultValue = "all") String visibility,
            @RequestParam(name = "rating", required = false) String ratingParam,
            @RequestParam(name = "q", required = false) String qParam,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        Boolean hiddenFilter = switch (visibility != null ? visibility.trim().toLowerCase() : "all") {
            case "hidden" -> Boolean.TRUE;
            case "visible" -> Boolean.FALSE;
            default -> null;
        };
        Integer ratingFilter = PaginationUtils.parsePositiveInt(ratingParam);
        if (ratingFilter != null && (ratingFilter < 1 || ratingFilter > 5)) {
            ratingFilter = null;
        }
        String cleanKeyword = PaginationUtils.clampKeyword(qParam, 100);
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_PAGE_SIZE)) : DEFAULT_PAGE_SIZE;

        Page<ProductReview> reviewPage = reviewService.searchReviewsForAdmin(
                hiddenFilter, ratingFilter, cleanKeyword, page, size);

        Set<String> verifiedPairs = loadVerifiedPairs(reviewPage.getContent());
        PageResponse<AdminReviewDto> mapped = PageResponse.from(
                reviewPage,
                r -> {
                    Integer uid = r.getUser() != null ? r.getUser().getUserId() : null;
                    Integer pid = r.getProduct() != null ? r.getProduct().getProductId() : null;
                    boolean verified = uid != null && pid != null && verifiedPairs.contains(uid + ":" + pid);
                    return AdminReviewDto.from(r, verified);
                });

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(mapped));
    }

    @PatchMapping("/{id}/visibility")
    public ResponseEntity<ApiResponse<AdminReviewDto>> setVisibility(
            @PathVariable("id") Integer id,
            @Valid @RequestBody AdminReviewVisibilityRequest request) {
        ProductReview updated = reviewService.setReviewHidden(id, Boolean.TRUE.equals(request.hidden()));
        Integer uid = updated.getUser() != null ? updated.getUser().getUserId() : null;
        Integer pid = updated.getProduct() != null ? updated.getProduct().getProductId() : null;
        boolean verified = uid != null && pid != null && reviewService.isVerifiedBuyer(pid, uid);
        String msg = Boolean.TRUE.equals(updated.getHidden())
                ? "Đã ẩn đánh giá khỏi trang sản phẩm."
                : "Đã hiển thị lại đánh giá.";
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, AdminReviewDto.from(updated, verified)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteReview(@PathVariable("id") Integer id) {
        reviewService.deleteReviewByAdmin(id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã xóa đánh giá #" + id + ".", null));
    }

    private Set<String> loadVerifiedPairs(List<ProductReview> reviews) {
        if (reviews == null || reviews.isEmpty()) {
            return Set.of();
        }
        List<Integer> productIds = reviews.stream()
                .map(r -> r.getProduct() != null ? r.getProduct().getProductId() : null)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<Integer> userIds = reviews.stream()
                .map(r -> r.getUser() != null ? r.getUser().getUserId() : null)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (productIds.isEmpty() || userIds.isEmpty()) {
            return Set.of();
        }
        Set<String> pairs = new HashSet<>();
        for (Object[] row : orderDetailRepository.findVerifiedBuyerPairs(productIds, userIds)) {
            if (row != null && row.length >= 2 && row[0] != null && row[1] != null) {
                pairs.add(row[0] + ":" + row[1]);
            }
        }
        return pairs;
    }
}
