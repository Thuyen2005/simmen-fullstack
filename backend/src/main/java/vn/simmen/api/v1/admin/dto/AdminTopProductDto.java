package vn.simmen.api.v1.admin.dto;

import vn.simmen.dto.TopProductStat;
import vn.simmen.util.WebAssetUtils;

public record AdminTopProductDto(
        Integer productId,
        String productName,
        String image,
        long totalSold,
        long totalRevenue) {

    public static AdminTopProductDto from(TopProductStat stat) {
        return new AdminTopProductDto(
                stat.productId(),
                stat.productName(),
                WebAssetUtils.resolveAssetSrc(stat.image()),
                stat.totalSold(),
                stat.totalRevenue());
    }
}
