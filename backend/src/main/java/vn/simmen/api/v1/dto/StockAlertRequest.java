package vn.simmen.api.v1.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StockAlertRequest(
        @NotBlank(message = "Vui lòng nhập email nhận thông báo.")
        @Email(message = "Định dạng email không hợp lệ.")
        @Size(max = 150, message = "Email tối đa 150 ký tự.")
        String email,
        Integer variantId,
        @Size(max = 20, message = "Size tối đa 20 ký tự.")
        String size,
        @Size(max = 50, message = "Tên màu tối đa 50 ký tự.")
        String colorName
) {
}
