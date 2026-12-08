package vn.simmen.api.v1.admin.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.Product;
import vn.simmen.entity.ProductReview;
import vn.simmen.entity.User;
import vn.simmen.util.WebAssetUtils;

public record AdminReviewDto(
        Integer reviewId,
        Integer productId,
        String productName,
        String productImage,
        Integer userId,
        String authorName,
        String authorUsername,
        int rating,
        String comment,
        boolean hidden,
        boolean verifiedBuyer,
        LocalDateTime createdAt) {

    public static AdminReviewDto from(ProductReview r, boolean verifiedBuyer) {
        Product p = r.getProduct();
        User u = r.getUser();
        String authorName = (u != null && u.getFullName() != null && !u.getFullName().isBlank())
                ? u.getFullName()
                : (u != null ? u.getUsername() : "Khách hàng");
        return new AdminReviewDto(
                r.getReviewId(),
                p != null ? p.getProductId() : null,
                p != null ? p.getProductName() : "",
                WebAssetUtils.resolveAssetSrc(p != null ? p.getImage() : null),
                u != null ? u.getUserId() : null,
                authorName,
                u != null ? u.getUsername() : "",
                r.getRating() != null ? r.getRating() : 5,
                r.getComment(),
                Boolean.TRUE.equals(r.getHidden()),
                verifiedBuyer,
                r.getCreatedAt());
    }
}
