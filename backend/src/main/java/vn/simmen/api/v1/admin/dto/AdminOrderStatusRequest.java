package vn.simmen.api.v1.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AdminOrderStatusRequest(
        @NotNull(message = "Vui lòng chọn trạng thái đơn hàng.")
        @Min(value = 0, message = "Trạng thái đơn hàng không hợp lệ.")
        @Max(value = 3, message = "Trạng thái đơn hàng không hợp lệ.")
        Integer status) {
}
