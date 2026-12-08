package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;

public record PendingReviewProductDto(
        Integer productId,
        String productName,
        String productImage,
        Integer lastOrderId,
        LocalDateTime lastOrderDate) {
}
