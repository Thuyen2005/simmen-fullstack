package vn.simmen.api.v1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CartUpdateRequest(
        @NotBlank(message = "Thiếu khóa sản phẩm trong giỏ hàng.")
        String key,
        @NotNull(message = "Thiếu số lượng cập nhật.")
        Integer quantity) {
}
