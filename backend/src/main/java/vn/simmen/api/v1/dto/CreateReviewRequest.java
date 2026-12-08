package vn.simmen.api.v1.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReviewRequest(
        @NotNull(message = "Vui lòng chọn số sao đánh giá.")
        @Min(value = 1, message = "Số sao đánh giá phải từ 1 đến 5.")
        @Max(value = 5, message = "Số sao đánh giá phải từ 1 đến 5.")
        Integer rating,

        @NotBlank(message = "Vui lòng nhập nội dung đánh giá.")
        @Size(max = 500, message = "Nội dung đánh giá tối đa 500 ký tự.")
        String comment) {
}
