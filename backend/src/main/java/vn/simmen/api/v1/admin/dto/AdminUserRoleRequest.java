package vn.simmen.api.v1.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AdminUserRoleRequest(
        @NotNull(message = "Vui lòng chọn vai trò.")
        @Min(value = 0, message = "Vai trò không hợp lệ.")
        @Max(value = 1, message = "Vai trò không hợp lệ.")
        Integer role) {
}
