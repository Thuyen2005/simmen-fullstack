package vn.simmen.api.v1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Vui lòng nhập tên đăng nhập")
        @Size(max = 100, message = "Tên đăng nhập tối đa 100 ký tự")
        String username,

        @NotBlank(message = "Vui lòng nhập mật khẩu")
        @Size(max = 100, message = "Mật khẩu tối đa 100 ký tự")
        String password,

        @Size(max = 20, message = "Mã xác nhận không hợp lệ")
        String captcha) {
}
