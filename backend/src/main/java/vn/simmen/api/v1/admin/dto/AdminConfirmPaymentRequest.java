package vn.simmen.api.v1.admin.dto;

import jakarta.validation.constraints.Size;

public record AdminConfirmPaymentRequest(
        @Size(max = 64, message = "Mã tham chiếu ngân hàng tối đa 64 ký tự.")
        String referenceNo,
        @Size(max = 300, message = "Ghi chú đối soát tối đa 300 ký tự.")
        String note) {
}
