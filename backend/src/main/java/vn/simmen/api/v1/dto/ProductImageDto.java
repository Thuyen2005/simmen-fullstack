package vn.simmen.api.v1.dto;

import vn.simmen.entity.ProductImage;
import vn.simmen.util.WebAssetUtils;

public record ProductImageDto(
        Integer imageId,
        String imageUrl,
        String altText,
        int sortOrder,
        boolean primary) {

    public static ProductImageDto from(ProductImage img, String fallbackAlt) {
        String alt = (img.getAltText() != null && !img.getAltText().isBlank())
                ? img.getAltText().trim()
                : fallbackAlt;
        return new ProductImageDto(
                img.getImageId(),
                WebAssetUtils.resolveAssetSrc(img.getImageUrl()),
                alt,
                img.getSortOrder() != null ? img.getSortOrder() : 0,
                Boolean.TRUE.equals(img.getIsPrimary()));
    }
}
