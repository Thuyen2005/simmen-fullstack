package vn.simmen.service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.entity.Product;
import vn.simmen.entity.ProductReview;
import vn.simmen.entity.User;
import vn.simmen.repository.OrderDetailRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.ProductReviewRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.util.PaginationUtils;

@Service
public class ReviewService {

    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderDetailRepository orderDetailRepository;

    public ReviewService(ProductReviewRepository reviewRepository,
                         ProductRepository productRepository,
                         UserRepository userRepository,
                         OrderDetailRepository orderDetailRepository) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.orderDetailRepository = orderDetailRepository;
    }

    public record PagedReviewSummary(
            List<ProductReview> reviews,
            double averageRating,
            int totalReviews,
            int currentPage,
            int totalPages) {
    }

    public record FilteredReviewSummary(
            List<ProductReview> reviews,
            double averageRating,
            int totalReviews,
            long filteredTotal,
            int currentPage,
            int totalPages) {
    }

    @Transactional(readOnly = true)
    public PagedReviewSummary getProductReviews(Integer productId, int page, int size) {
        FilteredReviewSummary filtered = getProductReviewsByRating(productId, null, page, size);
        int totalPages = Math.max(1, filtered.totalPages());
        return new PagedReviewSummary(
                filtered.reviews(),
                filtered.averageRating(),
                filtered.totalReviews(),
                filtered.currentPage(),
                totalPages);
    }

    @Transactional(readOnly = true)
    public FilteredReviewSummary getProductReviewsByRating(
            Integer productId, Integer ratingFilter, int page, int size) {
        if (productId == null) {
            return new FilteredReviewSummary(List.of(), 0.0, 0, 0L, 1, 0);
        }
        double average = 0.0;
        long totalCount = 0L;
        List<Object[]> statsRows = reviewRepository.findReviewStatsByProductId(productId);
        if (statsRows != null && !statsRows.isEmpty() && statsRows.get(0) != null && statsRows.get(0).length >= 2) {
            Object[] row = statsRows.get(0);
            if (row[0] instanceof Number avgNum) {
                average = Math.round(avgNum.doubleValue() * 10.0) / 10.0;
            }
            if (row[1] instanceof Number cntNum) {
                totalCount = cntNum.longValue();
            }
        }
        if (totalCount <= 0L) {
            return new FilteredReviewSummary(List.of(), 0.0, 0, 0L, 1, 0);
        }
        int safeSize = Math.max(1, Math.min(size, 30));
        Integer validStar = (ratingFilter != null && ratingFilter >= 1 && ratingFilter <= 5) ? ratingFilter : null;
        Page<ProductReview> reviewPage = PaginationUtils.fetchClampedPage(
                page, safeSize, null,
                pageable -> validStar != null
                        ? reviewRepository.findByProduct_ProductIdAndHiddenFalseAndRatingOrderByCreatedAtDescReviewIdDesc(
                                productId, validStar, pageable)
                        : reviewRepository.findByProduct_ProductIdAndHiddenFalseOrderByCreatedAtDescReviewIdDesc(
                                productId, pageable));
        long filteredTotal = reviewPage.getTotalElements();
        int totalPages = filteredTotal == 0L ? 0 : reviewPage.getTotalPages();
        int currentPage = reviewPage.getNumber() + 1;
        return new FilteredReviewSummary(
                reviewPage.getContent(),
                average,
                (int) Math.min(Integer.MAX_VALUE, totalCount),
                filteredTotal,
                currentPage,
                totalPages);
    }

    @Transactional(readOnly = true)
    public Set<Integer> findVerifiedBuyerUserIds(Integer productId, Collection<Integer> userIds) {
        if (productId == null || userIds == null || userIds.isEmpty()) {
            return Set.of();
        }
        List<Integer> verified = orderDetailRepository.findVerifiedBuyerUserIds(productId, userIds);
        return verified != null ? Set.copyOf(verified) : Set.of();
    }

    @Transactional(readOnly = true)
    public boolean isVerifiedBuyer(Integer productId, Integer userId) {
        if (productId == null || userId == null) {
            return false;
        }
        return !findVerifiedBuyerUserIds(productId, List.of(userId)).isEmpty();
    }

    @Transactional(readOnly = true)
    public List<ProductReview> getUserReviews(Integer userId) {
        if (userId == null) {
            return List.of();
        }
        return reviewRepository.findByUser_UserIdOrderByCreatedAtDescReviewIdDesc(userId);
    }

    @Transactional(readOnly = true)
    public List<Object[]> findCompletedOrderProducts(Integer userId) {
        if (userId == null) {
            return List.of();
        }
        return orderDetailRepository.findCompletedOrderProductsByUserId(userId);
    }

    @Transactional(readOnly = true)
    public Map<Integer, Long> getRatingBreakdown(Integer productId) {
        Map<Integer, Long> breakdown = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            breakdown.put(star, 0L);
        }
        if (productId == null) {
            return Collections.unmodifiableMap(breakdown);
        }
        List<Object[]> rows = reviewRepository.countRatingsByProductId(productId);
        if (rows != null) {
            for (Object[] row : rows) {
                if (row != null && row.length >= 2 && row[0] instanceof Number starNum && row[1] instanceof Number cntNum) {
                    int star = starNum.intValue();
                    if (breakdown.containsKey(star)) {
                        breakdown.put(star, cntNum.longValue());
                    }
                }
            }
        }
        return Collections.unmodifiableMap(breakdown);
    }

    @Transactional
    public ProductReview submitReview(Integer productId, Integer userId, int rating, String rawComment) {
        if (userId == null) {
            throw new IllegalArgumentException("Vui lòng đăng nhập để gửi đánh giá.");
        }
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Số sao đánh giá phải từ 1 đến 5.");
        }
        String cleanComment = rawComment != null ? rawComment.trim() : "";
        if (cleanComment.isEmpty() || cleanComment.length() > 500) {
            throw new IllegalArgumentException("Nội dung đánh giá phải từ 1 đến 500 ký tự.");
        }

        Product product = productRepository.findByProductIdAndActiveTrue(productId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại."));
        User user = userRepository.getReferenceById(userId);

        ProductReview review = new ProductReview();
        review.setProduct(product);
        review.setUser(user);
        review.setRating(rating);
        review.setComment(cleanComment);
        review.setHidden(Boolean.FALSE);
        review.setCreatedAt(LocalDateTime.now());
        return reviewRepository.save(review);
    }

    @Transactional(readOnly = true)
    public Page<ProductReview> searchReviewsForAdmin(
            Boolean hiddenFilter, Integer ratingFilter, String keyword, int page, int size) {
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);
        String pattern = PaginationUtils.escapeLikePattern(cleanKeyword);
        Integer validStar = (ratingFilter != null && ratingFilter >= 1 && ratingFilter <= 5) ? ratingFilter : null;
        Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("reviewId"));
        return PaginationUtils.fetchClampedPage(
                page, size, sort,
                pageable -> reviewRepository.searchAdminReviews(hiddenFilter, validStar, pattern, pageable));
    }

    @Transactional(readOnly = true)
    public long countAllReviews() {
        return reviewRepository.count();
    }

    @Transactional(readOnly = true)
    public long countHiddenReviews() {
        return reviewRepository.countByHiddenTrue();
    }

    @Transactional
    public ProductReview setReviewHidden(Integer reviewId, boolean hidden) {
        ProductReview review = reviewRepository.findWithDetailsByReviewId(reviewId)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy đánh giá #" + reviewId + "."));
        review.setHidden(hidden);
        return reviewRepository.save(review);
    }

    @Transactional
    public void deleteReviewByAdmin(Integer reviewId) {
        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy đánh giá #" + reviewId + "."));
        reviewRepository.delete(review);
    }
}
