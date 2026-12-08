package vn.simmen.service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.entity.Product;
import vn.simmen.entity.ProductReview;
import vn.simmen.entity.User;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.ProductReviewRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.util.PaginationUtils;

@Service
public class ReviewService {

    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public ReviewService(ProductReviewRepository reviewRepository,
                         ProductRepository productRepository,
                         UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    public record PagedReviewSummary(
            List<ProductReview> reviews,
            double averageRating,
            int totalReviews,
            int currentPage,
            int totalPages) {
    }

    @Transactional(readOnly = true)
    public PagedReviewSummary getProductReviews(Integer productId, int page, int size) {
        if (productId == null) {
            return new PagedReviewSummary(List.of(), 0.0, 0, 1, 1);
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
            return new PagedReviewSummary(List.of(), 0.0, 0, 1, 1);
        }
        int safeSize = Math.max(1, Math.min(size, 30));
        Page<ProductReview> reviewPage = PaginationUtils.fetchClampedPage(
                page, safeSize, null,
                pageable -> reviewRepository.findByProduct_ProductIdOrderByCreatedAtDescReviewIdDesc(productId, pageable));
        int totalPages = Math.max(1, reviewPage.getTotalPages());
        int currentPage = reviewPage.getNumber() + 1;
        return new PagedReviewSummary(
                reviewPage.getContent(),
                average,
                (int) Math.min(Integer.MAX_VALUE, totalCount),
                currentPage,
                totalPages);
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
        review.setCreatedAt(LocalDateTime.now());
        return reviewRepository.save(review);
    }
}
