package vn.simmen.api.v1.dto;

import vn.simmen.entity.StockAlert;

public record StockAlertResponse(
        Long alertId,
        Integer productId,
        String size,
        String colorName,
        String email,
        String status,
        boolean alreadySubscribed
) {
    public static StockAlertResponse from(StockAlert alert, boolean alreadySubscribed) {
        return new StockAlertResponse(
                alert.getAlertId(),
                alert.getProductId(),
                alert.getSize(),
                alert.getColorName(),
                alert.getEmail(),
                alert.getStatus(),
                alreadySubscribed
        );
    }
}
