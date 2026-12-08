package vn.simmen.api.v1.admin.dto;

public record AdminOrderStatusResponse(
        AdminOrderDetailDto order,
        boolean unpaidOnlineWarning) {
}
