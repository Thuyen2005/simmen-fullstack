package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.ProductReview;

public record ProductReviewDto(
        Integer reviewId,
        String authorName,
        int rating,
        String comment,
        LocalDateTime createdAt,
        boolean verifiedBuyer) {

    public static ProductReviewDto from(ProductReview review) {
        return from(review, false);
    }

    public static ProductReviewDto from(ProductReview review, boolean verifiedBuyer) {
        String author = "Khách hàng";
        if (review.getUser() != null) {
            String fullName = review.getUser().getFullName();
            if (fullName != null && !fullName.isBlank()) {
                author = fullName.trim();
            } else if (review.getUser().getUsername() != null) {
                author = review.getUser().getUsername();
            }
        }
        return new ProductReviewDto(
                review.getReviewId(),
                author,
                review.getRating() != null ? review.getRating() : 5,
                review.getComment(),
                review.getCreatedAt(),
                verifiedBuyer);
    }

    public static ProductReviewDto fromSubmitted(ProductReview review, String authorName, boolean verifiedBuyer) {
        String safeAuthor = (authorName != null && !authorName.isBlank()) ? authorName.trim() : "Khách hàng";
        return new ProductReviewDto(
                review.getReviewId(),
                safeAuthor,
                review.getRating() != null ? review.getRating() : 5,
                review.getComment(),
                review.getCreatedAt(),
                verifiedBuyer);
    }
}
