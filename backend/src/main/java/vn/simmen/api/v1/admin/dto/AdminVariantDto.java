package vn.simmen.api.v1.admin.dto;

import vn.simmen.entity.Product;
import vn.simmen.entity.ProductVariant;

public record AdminVariantDto(
        Integer variantId,
        String sku,
        String size,
        String colorName,
        String colorHex,
        int stock,
        Long priceOverride,
        long effectivePrice,
        boolean active) {

    public static AdminVariantDto from(ProductVariant v, Product fallbackProduct) {
        return new AdminVariantDto(
                v.getVariantId(),
                v.getSku(),
                v.getSize(),
                v.getColorName(),
                v.getColorHex(),
                v.getStock() != null ? v.getStock() : 0,
                v.getPriceOverride(),
                v.getEffectivePrice(fallbackProduct),
                Boolean.TRUE.equals(v.getActive()));
    }
}
