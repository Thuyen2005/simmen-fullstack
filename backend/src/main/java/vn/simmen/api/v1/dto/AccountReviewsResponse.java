package vn.simmen.api.v1.dto;

import java.util.List;

public record AccountReviewsResponse(
        List<MyReviewDto> reviews,
        List<PendingReviewProductDto> pendingProducts) {
}
