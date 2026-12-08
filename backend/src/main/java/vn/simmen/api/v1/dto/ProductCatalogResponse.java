package vn.simmen.api.v1.dto;

import java.util.List;

import vn.simmen.api.v1.common.PageResponse;

public record ProductCatalogResponse(
        PageResponse<ProductSummaryDto> products,
        List<String> availableSizes) {
}
