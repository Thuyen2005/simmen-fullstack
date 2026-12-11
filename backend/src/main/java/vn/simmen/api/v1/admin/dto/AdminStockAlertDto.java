package vn.simmen.api.v1.admin.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.Product;
import vn.simmen.entity.StockAlert;
import vn.simmen.util.WebAssetUtils;

public record AdminStockAlertDto(
        Long alertId,
        Integer productId,
        String productName,
        String productImage,
        Integer productStock,
        String size,
        String colorName,
        String email,
        String status,
        LocalDateTime createdAt,
        LocalDateTime notifiedAt
) {
    public static AdminStockAlertDto from(StockAlert alert, Product product) {
        String name = product != null ? product.getProductName() : ("Sản phẩm #" + alert.getProductId());
        String image = product != null ? WebAssetUtils.resolveAssetSrc(product.getImage()) : WebAssetUtils.resolveAssetSrc(null);
        Integer stock = product != null ? product.getStock() : 0;
        return new AdminStockAlertDto(
                alert.getAlertId(),
                alert.getProductId(),
                name,
                image,
                stock,
                alert.getSize(),
                alert.getColorName(),
                alert.getEmail(),
                alert.getStatus(),
                alert.getCreatedAt(),
                alert.getNotifiedAt());
    }
}
