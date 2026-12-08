package vn.simmen.api.v1.admin.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminVoucherRequest(
        @NotBlank(message = "Mã giảm giá không được để trống.")
        @Size(max = 30, message = "Mã giảm giá tối đa 30 ký tự.")
        String code,

        @NotBlank(message = "Loại giảm giá không được để trống.")
        String discountType,

        @NotNull(message = "Vui lòng nhập giá trị giảm.")
        @Min(value = 1, message = "Giá trị giảm giá phải lớn hơn 0.")
        @Max(value = 1_000_000_000L, message = "Giá trị giảm giá vượt quá giới hạn.")
        Long discountValue,

        @Min(value = 0, message = "Giảm tối đa không được âm.")
        @Max(value = 1_000_000_000L, message = "Giảm tối đa vượt quá giới hạn.")
        Long maxDiscount,

        @Min(value = 0, message = "Đơn tối thiểu không được âm.")
        @Max(value = 1_000_000_000L, message = "Đơn tối thiểu vượt quá giới hạn.")
        Long minOrderAmount,

        @NotNull(message = "Vui lòng nhập giới hạn lượt dùng.")
        @Min(value = 1, message = "Giới hạn lượt dùng phải lớn hơn 0.")
        @Max(value = 1_000_000, message = "Giới hạn lượt dùng tối đa 1.000.000.")
        Integer usageLimit,

        LocalDateTime expiresAt,
        Boolean active) {
}
