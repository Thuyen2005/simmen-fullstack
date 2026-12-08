package vn.simmen.api.v1.admin.dto;

import jakarta.validation.constraints.NotNull;

public record AdminReviewVisibilityRequest(
        @NotNull(message = "Vui lòng chọn trạng thái hiển thị.")
        Boolean hidden) {
}
