package vn.simmen.api.v1.dto;

import vn.simmen.model.CartItem;
import vn.simmen.util.WebAssetUtils;

public record CartItemDto(
        String key,
        Integer productId,
        Integer variantId,
        String productName,
        String image,
        String size,
        String colorName,
        long price,
        int quantity,
        int stock,
        long subTotal) {

    public static CartItemDto from(CartItem item) {
        return new CartItemDto(
                item.getKey(),
                item.getProductId(),
                item.getVariantId(),
                item.getProductName(),
                WebAssetUtils.resolveAssetSrc(item.getImage()),
                item.getSize(),
                item.getColorName(),
                item.getPrice(),
                item.getQuantity(),
                item.getStock(),
                item.getSubTotal());
    }
}
