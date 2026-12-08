package vn.simmen.api.v1.dto;

import vn.simmen.entity.OrderViewItem;
import vn.simmen.util.WebAssetUtils;

public record OrderItemDto(
        Integer detailId,
        Integer productId,
        String productName,
        String image,
        Integer variantId,
        String colorName,
        String size,
        String sku,
        Integer quantity,
        Long unitPrice,
        Long subTotal) {

    public static OrderItemDto from(OrderViewItem item) {
        return new OrderItemDto(
                item.getDetailId(),
                item.getProductId(),
                item.getProductName(),
                WebAssetUtils.resolveAssetSrc(item.getImage()),
                item.getVariantId(),
                item.getColorName(),
                item.getSize(),
                item.getSku(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubTotal());
    }
}
