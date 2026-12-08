package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.Product;
import vn.simmen.entity.ProductReview;
import vn.simmen.util.WebAssetUtils;

public record MyReviewDto(
        Integer reviewId,
        Integer productId,
        String productName,
        String productImage,
        int rating,
        String comment,
        LocalDateTime createdAt,
        boolean verifiedBuyer) {

    public static MyReviewDto from(ProductReview review, boolean verifiedBuyer) {
        Product product = review.getProduct();
        Integer productId = product != null ? product.getProductId() : null;
        String productName = product != null ? product.getProductName() : "";
        String productImage = WebAssetUtils.resolveAssetSrc(product != null ? product.getImage() : null);
        int safeRating = review.getRating() != null ? review.getRating() : 5;
        return new MyReviewDto(
                review.getReviewId(),
                productId,
                productName,
                productImage,
                safeRating,
                review.getComment(),
                review.getCreatedAt(),
                verifiedBuyer);
    }
}
