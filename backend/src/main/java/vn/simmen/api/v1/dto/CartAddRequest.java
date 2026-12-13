package vn.simmen.api.v1.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import vn.simmen.service.CartService;

public record CartAddRequest(
        @NotNull(message = "Thiếu mã sản phẩm.")
        @Min(value = 1, message = "Mã sản phẩm không hợp lệ.")
        Integer productId,
        Integer variantId,
        String size,
        @Min(value = 1, message = "Số lượng tối thiểu là 1.")
        @Max(value = CartService.MAX_ITEM_QUANTITY, message = "Số lượng vượt quá giới hạn cho phép.")
        Integer quantity) {

    public int resolvedQuantity() {
        return quantity != null ? quantity : 1;
    }
}
