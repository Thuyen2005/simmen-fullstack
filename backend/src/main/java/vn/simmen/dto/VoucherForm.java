package vn.simmen.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import vn.simmen.entity.Voucher;

/**
 * Validated form DTO for creating or updating store vouchers in Admin.
 */
public class VoucherForm {

    private Integer voucherId;

    @NotBlank(message = "Mã giảm giá không được để trống.")
    @Size(max = 30, message = "Mã giảm giá tối đa 30 ký tự.")
    private String code;

    @NotBlank(message = "Loại giảm giá không được để trống.")
    @Pattern(regexp = "^(?i)(FIXED|PERCENT)$", message = "Loại giảm giá phải là FIXED hoặc PERCENT.")
    private String discountType = "FIXED";

    @NotNull(message = "Giá trị giảm giá không được để trống.")
    @Min(value = 1, message = "Giá trị giảm giá phải lớn hơn 0.")
    @Max(value = 100_000_000L, message = "Giá trị giảm giá tối đa 100.000.000.")
    private Long discountValue = 50_000L;

    @Min(value = 0, message = "Giảm tối đa phải lớn hơn hoặc bằng 0.")
    @Max(value = 100_000_000L, message = "Giảm tối đa không được vượt quá 100.000.000.")
    private Long maxDiscount;

    @NotNull(message = "Đơn tối thiểu không được để trống.")
    @Min(value = 0, message = "Đơn tối thiểu phải lớn hơn hoặc bằng 0.")
    @Max(value = 1_000_000_000L, message = "Đơn tối thiểu tối đa 1.000.000.000đ.")
    private Long minOrderAmount = 0L;

    @NotNull(message = "Giới hạn lượt không được để trống.")
    @Min(value = 1, message = "Giới hạn lượt phải lớn hơn 0.")
    @Max(value = 1_000_000, message = "Giới hạn lượt tối đa 1.000.000.")
    private Integer usageLimit = 100;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiresDate;

    private Boolean active;

    public static VoucherForm fromEntity(Voucher v) {
        VoucherForm form = new VoucherForm();
        if (v == null) {
            return form;
        }
        form.setVoucherId(v.getVoucherId());
        form.setCode(v.getCode());
        form.setDiscountType(v.getDiscountType() != null ? v.getDiscountType() : "FIXED");
        form.setDiscountValue(v.getDiscountValue());
        form.setMaxDiscount(v.getMaxDiscount());
        form.setMinOrderAmount(v.getMinOrderAmount() != null ? v.getMinOrderAmount() : 0L);
        form.setUsageLimit(v.getUsageLimit() != null ? v.getUsageLimit() : 100);
        form.setExpiresDate(v.getExpiresAt() != null ? v.getExpiresAt().toLocalDate() : null);
        form.setActive(v.getActive());
        return form;
    }

    public Voucher toEntity() {
        Voucher v = new Voucher();
        v.setVoucherId(this.voucherId);
        v.setCode(this.code);
        v.setDiscountType(this.discountType);
        v.setDiscountValue(this.discountValue);
        v.setMaxDiscount(this.maxDiscount);
        v.setMinOrderAmount(this.minOrderAmount);
        v.setUsageLimit(this.usageLimit);
        v.setExpiresAt(getExpiresAt());
        v.setActive(Boolean.TRUE.equals(this.active));
        return v;
    }

    public LocalDateTime getExpiresAt() {
        return expiresDate != null ? expiresDate.atTime(23, 59, 59) : null;
    }

    public Integer getVoucherId() {
        return voucherId;
    }

    public void setVoucherId(Integer voucherId) {
        this.voucherId = voucherId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDiscountType() {
        return discountType;
    }

    public void setDiscountType(String discountType) {
        this.discountType = discountType;
    }

    public Long getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(Long discountValue) {
        this.discountValue = discountValue;
    }

    public Long getMaxDiscount() {
        return maxDiscount;
    }

    public void setMaxDiscount(Long maxDiscount) {
        this.maxDiscount = maxDiscount;
    }

    public Long getMinOrderAmount() {
        return minOrderAmount;
    }

    public void setMinOrderAmount(Long minOrderAmount) {
        this.minOrderAmount = minOrderAmount;
    }

    public Integer getUsageLimit() {
        return usageLimit;
    }

    public void setUsageLimit(Integer usageLimit) {
        this.usageLimit = usageLimit;
    }

    public LocalDate getExpiresDate() {
        return expiresDate;
    }

    public void setExpiresDate(LocalDate expiresDate) {
        this.expiresDate = expiresDate;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
