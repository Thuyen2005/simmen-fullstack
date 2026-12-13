package vn.simmen.api.v1.dto;

import jakarta.validation.constraints.NotBlank;

public record CartRemoveRequest(
        @NotBlank(message = "Thiếu khóa sản phẩm cần xóa.")
        String key) {
}
