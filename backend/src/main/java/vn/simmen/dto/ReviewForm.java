package vn.simmen.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Validated form DTO for submitting a customer product review.
 */
public class ReviewForm {

    @NotNull(message = "Vui lòng chọn số sao đánh giá.")
    @Min(value = 1, message = "Số sao đánh giá phải từ 1 đến 5.")
    @Max(value = 5, message = "Số sao đánh giá phải từ 1 đến 5.")
    private Integer rating = 5;

    @NotBlank(message = "Vui lòng nhập nội dung đánh giá hợp lệ (1–500 ký tự).")
    @Size(max = 500, message = "Nội dung đánh giá tối đa 500 ký tự.")
    private String comment;

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment != null ? comment.trim() : null;
    }
}
