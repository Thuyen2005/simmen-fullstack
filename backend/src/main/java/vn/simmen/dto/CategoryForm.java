package vn.simmen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CategoryForm {

    private Integer categoryId;

    @NotBlank(message = "Vui lòng nhập tên danh mục.")
    @Size(max = 100, message = "Tên danh mục tối đa 100 ký tự.")
    private String categoryName;

    @Size(max = 255, message = "Mô tả tối đa 255 ký tự.")
    private String description;

    public CategoryForm() {
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
