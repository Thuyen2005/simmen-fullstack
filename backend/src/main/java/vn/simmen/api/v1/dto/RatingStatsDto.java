package vn.simmen.api.v1.dto;

import java.util.Map;

public record RatingStatsDto(
        double averageRating,
        int totalReviews,
        Map<Integer, Long> starCounts) {
}
