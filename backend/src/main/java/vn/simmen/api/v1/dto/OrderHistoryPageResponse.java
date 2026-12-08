package vn.simmen.api.v1.dto;

import java.util.Map;

import vn.simmen.api.v1.common.PageResponse;

public record OrderHistoryPageResponse(
        PageResponse<OrderSummaryDto> page,
        Map<String, Long> statusCounts) {
}
