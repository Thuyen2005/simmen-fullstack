package vn.simmen.api.v1.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

import vn.simmen.api.v1.dto.ProductImageDto;
import vn.simmen.entity.Product;
import vn.simmen.util.WebAssetUtils;

public record AdminProductDetailDto(
        Integer productId,
        String productName,
        Integer categoryId,
        String categoryName,
        long price,
        int stock,
        String sizeList,
        List<String> sizes,
        String description,
        String image,
        boolean active,
        LocalDateTime createdAt,
        List<AdminVariantDto> variants,
        List<ProductImageDto> galleryImages) {

    public static AdminProductDetailDto from(
            Product p,
            List<AdminVariantDto> variants,
            List<ProductImageDto> galleryImages) {
        return new AdminProductDetailDto(
                p.getProductId(),
                p.getProductName(),
                p.getCategory() != null ? p.getCategory().getCategoryId() : null,
                p.getCategory() != null ? p.getCategory().getCategoryName() : "",
                p.getPrice() != null ? p.getPrice() : 0L,
                p.getStock() != null ? p.getStock() : 0,
                p.getSizeList(),
                p.getSizes(),
                p.getDescription(),
                WebAssetUtils.resolveAssetSrc(p.getImage()),
                Boolean.TRUE.equals(p.getActive()),
                p.getCreatedAt(),
                variants,
                galleryImages);
    }
}
