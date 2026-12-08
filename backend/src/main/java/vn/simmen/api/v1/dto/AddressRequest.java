package vn.simmen.api.v1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @Size(max = 50, message = "Nhãn địa chỉ tối đa 50 ký tự.")
        String label,

        @NotBlank(message = "Vui lòng nhập họ tên người nhận.")
        @Size(max = 100, message = "Họ tên người nhận tối đa 100 ký tự.")
        String receiverName,

        @NotBlank(message = "Vui lòng nhập số điện thoại nhận hàng.")
        @Pattern(regexp = "^0\\d{8,10}$", message = "Số điện thoại phải bắt đầu bằng 0 và gồm 9–11 chữ số.")
        String receiverPhone,

        @NotBlank(message = "Vui lòng nhập địa chỉ giao hàng.")
        @Size(max = 255, message = "Địa chỉ giao hàng tối đa 255 ký tự.")
        String addressLine,

        Boolean isDefault) {
}
