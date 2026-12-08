package vn.simmen.api.v1.admin.dto;

import vn.simmen.entity.Product;
import vn.simmen.util.WebAssetUtils;

public record AdminLowStockProductDto(
        Integer productId,
        String productName,
        String categoryName,
        int stock,
        long price,
        String image,
        boolean active) {

    public static AdminLowStockProductDto from(Product p) {
        return new AdminLowStockProductDto(
                p.getProductId(),
                p.getProductName(),
                p.getCategory() != null ? p.getCategory().getCategoryName() : "",
                p.getStock() != null ? p.getStock() : 0,
                p.getPrice() != null ? p.getPrice() : 0L,
                WebAssetUtils.resolveAssetSrc(p.getImage()),
                Boolean.TRUE.equals(p.getActive()));
    }
}
