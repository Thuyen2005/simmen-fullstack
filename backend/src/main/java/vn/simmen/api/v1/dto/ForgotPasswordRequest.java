package vn.simmen.api.v1.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequest(
        @NotBlank(message = "Vui lòng nhập email")
        @Email(message = "Định dạng Email không hợp lệ")
        @Size(max = 100, message = "Email tối đa 100 ký tự")
        String email) {
}
