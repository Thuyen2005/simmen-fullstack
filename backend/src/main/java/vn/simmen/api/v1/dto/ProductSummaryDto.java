package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;
import java.util.List;

import vn.simmen.entity.Product;
import vn.simmen.util.WebAssetUtils;

public record ProductSummaryDto(
        Integer productId,
        String productName,
        Long price,
        Integer stock,
        List<String> sizes,
        String image,
        Integer categoryId,
        String categoryName,
        boolean inStock,
        LocalDateTime createdAt) {

    public static ProductSummaryDto from(Product p) {
        int stockVal = p.getStock() != null ? p.getStock() : 0;
        return new ProductSummaryDto(
                p.getProductId(),
                p.getProductName(),
                p.getPrice(),
                stockVal,
                p.getSizes(),
                WebAssetUtils.resolveAssetSrc(p.getImage()),
                p.getCategory() != null ? p.getCategory().getCategoryId() : null,
                p.getCategory() != null ? p.getCategory().getCategoryName() : "",
                stockVal > 0 && Boolean.TRUE.equals(p.getActive()),
                p.getCreatedAt());
    }
}
