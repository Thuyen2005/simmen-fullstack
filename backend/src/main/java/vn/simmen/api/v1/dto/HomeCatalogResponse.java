package vn.simmen.api.v1.dto;

import java.util.List;

public record HomeCatalogResponse(
        List<ProductSummaryDto> featuredProducts,
        List<ProductSummaryDto> newestProducts,
        List<ProductSummaryDto> bestSellingProducts,
        List<CategoryDto> categories,
        List<PublicVoucherDto> activeVouchers,
        long freeshipThreshold) {
}
