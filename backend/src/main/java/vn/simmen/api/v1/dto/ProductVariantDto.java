package vn.simmen.api.v1.dto;

import vn.simmen.entity.Product;
import vn.simmen.entity.ProductVariant;

public record ProductVariantDto(
        Integer variantId,
        String sku,
        String size,
        String colorName,
        String colorHex,
        int stock,
        long effectivePrice) {

    public static ProductVariantDto from(ProductVariant v, Product product) {
        return new ProductVariantDto(
                v.getVariantId(),
                v.getSku(),
                v.getSize(),
                v.getColorName(),
                v.getColorHex(),
                v.getStock() != null ? v.getStock() : 0,
                v.getEffectivePrice(product));
    }
}
