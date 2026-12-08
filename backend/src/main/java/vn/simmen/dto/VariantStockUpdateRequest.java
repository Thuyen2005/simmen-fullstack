package vn.simmen.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Validated request DTO for inline variant stock, price override, and activation updates in Admin.
 */
public class VariantStockUpdateRequest {

    @Min(value = 0, message = "Tồn kho biến thể phải từ 0 đến 100.000.")
    @Max(value = 100_000, message = "Tồn kho biến thể phải từ 0 đến 100.000.")
    private int stock = 0;

    @Min(value = 0, message = "Giá riêng biến thể không được âm.")
    @Max(value = 1_000_000_000L, message = "Giá riêng biến thể tối đa 1.000.000.000đ.")
    private Long priceOverride;

    private boolean active = false;

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public Long getPriceOverride() {
        return priceOverride;
    }

    public void setPriceOverride(Long priceOverride) {
        this.priceOverride = priceOverride;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
