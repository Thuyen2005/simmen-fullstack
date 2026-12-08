package vn.simmen.api.v1.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

import vn.simmen.entity.Product;
import vn.simmen.util.WebAssetUtils;

public record AdminProductSummaryDto(
        Integer productId,
        String productName,
        Integer categoryId,
        String categoryName,
        long price,
        int stock,
        String sizeList,
        List<String> sizes,
        String image,
        boolean active,
        boolean lowStock,
        LocalDateTime createdAt) {

    public static AdminProductSummaryDto from(Product p, int lowStockThreshold) {
        int stockVal = p.getStock() != null ? p.getStock() : 0;
        return new AdminProductSummaryDto(
                p.getProductId(),
                p.getProductName(),
                p.getCategory() != null ? p.getCategory().getCategoryId() : null,
                p.getCategory() != null ? p.getCategory().getCategoryName() : "",
                p.getPrice() != null ? p.getPrice() : 0L,
                stockVal,
                p.getSizeList(),
                p.getSizes(),
                WebAssetUtils.resolveAssetSrc(p.getImage()),
                Boolean.TRUE.equals(p.getActive()),
                stockVal <= lowStockThreshold,
                p.getCreatedAt());
    }
}
