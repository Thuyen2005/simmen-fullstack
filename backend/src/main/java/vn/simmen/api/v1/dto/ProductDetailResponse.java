package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;
import java.util.List;

import vn.simmen.api.v1.common.PageResponse;

public record ProductDetailResponse(
        Integer productId,
        String productName,
        Long price,
        Integer stock,
        List<String> sizes,
        String image,
        String description,
        Integer categoryId,
        String categoryName,
        boolean inStock,
        LocalDateTime createdAt,
        List<ProductVariantDto> variants,
        List<ProductImageDto> galleryImages,
        RatingStatsDto ratingStats,
        PageResponse<ProductReviewDto> reviews,
        List<ProductSummaryDto> relatedProducts) {
}
