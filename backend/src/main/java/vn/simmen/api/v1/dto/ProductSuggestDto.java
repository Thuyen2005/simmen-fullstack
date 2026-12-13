package vn.simmen.api.v1.dto;

import vn.simmen.entity.Product;
import vn.simmen.util.WebAssetUtils;

public record ProductSuggestDto(
        Integer productId,
        String productName,
        Long price,
        String image,
        String categoryName) {

    public static ProductSuggestDto from(Product product) {
        return new ProductSuggestDto(
                product.getProductId(),
                product.getProductName(),
                product.getPrice(),
                WebAssetUtils.resolveAssetSrc(product.getImage()),
                product.getCategory() != null ? product.getCategory().getCategoryName() : "");
    }
}
