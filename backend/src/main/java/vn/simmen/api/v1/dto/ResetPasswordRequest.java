package vn.simmen.api.v1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "Thiếu mã khôi phục mật khẩu")
        @Size(max = 200, message = "Mã khôi phục không hợp lệ")
        String token,

        @NotBlank(message = "Mật khẩu mới không được để trống")
        @Size(min = 6, max = 64, message = "Mật khẩu mới phải từ 6 đến 64 ký tự")
        String newPassword,

        @NotBlank(message = "Vui lòng xác nhận mật khẩu mới")
        @Size(max = 72, message = "Mật khẩu xác nhận tối đa 72 ký tự")
        String confirmPassword) {
}
