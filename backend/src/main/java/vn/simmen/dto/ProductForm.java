package vn.simmen.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProductForm {

    private Integer productId;

    @NotBlank(message = "Vui lòng nhập tên sản phẩm.")
    @Size(max = 150, message = "Tên sản phẩm tối đa 150 ký tự.")
    private String productName;

    @NotNull(message = "Vui lòng chọn danh mục.")
    private Integer categoryId;

    @NotNull(message = "Vui lòng nhập giá bán.")
    @Min(value = 0, message = "Giá bán không được âm.")
    @Max(value = 1_000_000_000L, message = "Giá bán tối đa 1.000.000.000đ.")
    private Long price;

    @NotNull(message = "Vui lòng nhập số lượng tồn kho.")
    @Min(value = 0, message = "Tồn kho không được âm.")
    @Max(value = 100_000, message = "Tồn kho tối đa 100.000.")
    private Integer stock;

    @NotBlank(message = "Vui lòng nhập danh sách size (ví dụ: M,L,XL,XXL).")
    @Size(max = 50, message = "Danh sách size tối đa 50 ký tự.")
    private String sizeList = "M,L,XL,XXL";

    @Size(max = 4000, message = "Mô tả tối đa 4000 ký tự.")
    private String description;

    private Boolean active = true;

    private String existingImage;

    public ProductForm() {
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public Long getPrice() {
        return price;
    }

    public void setPrice(Long price) {
        this.price = price;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public String getSizeList() {
        return sizeList;
    }

    public void setSizeList(String sizeList) {
        this.sizeList = sizeList;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public String getExistingImage() {
        return existingImage;
    }

    public void setExistingImage(String existingImage) {
        this.existingImage = existingImage;
    }
}
