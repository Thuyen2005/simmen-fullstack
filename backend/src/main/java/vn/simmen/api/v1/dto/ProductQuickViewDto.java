package vn.simmen.api.v1.dto;

import java.util.List;

import vn.simmen.entity.Product;
import vn.simmen.util.WebAssetUtils;

public record ProductQuickViewDto(
        Integer productId,
        String productName,
        Long price,
        Integer stock,
        List<String> sizes,
        String image,
        String description,
        String categoryName,
        List<ProductVariantDto> variants) {

    public static ProductQuickViewDto from(Product product, List<ProductVariantDto> variants) {
        return new ProductQuickViewDto(
                product.getProductId(),
                product.getProductName(),
                product.getPrice(),
                product.getStock() != null ? product.getStock() : 0,
                product.getSizes(),
                WebAssetUtils.resolveAssetSrc(product.getImage()),
                product.getDescription(),
                product.getCategory() != null ? product.getCategory().getCategoryName() : "",
                variants);
    }
}
