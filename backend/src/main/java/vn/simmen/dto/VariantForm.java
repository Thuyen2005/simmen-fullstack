package vn.simmen.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class VariantForm {

    private Integer variantId;

    @Size(max = 50, message = "Mã SKU tối đa 50 ký tự.")
    private String sku;

    @NotBlank(message = "Size biến thể không được để trống.")
    @Size(max = 10, message = "Size tối đa 10 ký tự.")
    private String size;

    @Size(max = 40, message = "Tên màu tối đa 40 ký tự.")
    private String colorName = "Mặc định";

    @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Mã màu hex không hợp lệ.")
    private String colorHex = "#141216";

    @Min(value = 0, message = "Tồn kho biến thể không được âm.")
    @Max(value = 100000, message = "Tồn kho biến thể không hợp lệ.")
    private int stock = 0;

    @Min(value = 0, message = "Giá riêng biến thể không được âm.")
    @Max(value = 1_000_000_000L, message = "Giá riêng biến thể tối đa 1.000.000.000đ.")
    private Long priceOverride;

    public Integer getVariantId() {
        return variantId;
    }

    public void setVariantId(Integer variantId) {
        this.variantId = variantId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getColorName() {
        return colorName;
    }

    public void setColorName(String colorName) {
        this.colorName = colorName;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }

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
}
