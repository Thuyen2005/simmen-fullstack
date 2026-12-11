package vn.simmen.api.v1.admin.dto;

public record AdminStockAlertNotifyResponse(
        Integer productId,
        int notifiedCount
) {
}
