package vn.simmen.api.v1.admin.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.Voucher;

public record AdminVoucherDto(
        Integer voucherId,
        String code,
        String discountType,
        long discountValue,
        Long maxDiscount,
        long minOrderAmount,
        int usageLimit,
        int usedCount,
        LocalDateTime expiresAt,
        boolean active,
        boolean expired) {

    public static AdminVoucherDto from(Voucher v) {
        LocalDateTime expires = v.getExpiresAt();
        boolean isExpired = expires != null && expires.isBefore(LocalDateTime.now());
        return new AdminVoucherDto(
                v.getVoucherId(),
                v.getCode(),
                v.getDiscountType(),
                v.getDiscountValue() != null ? v.getDiscountValue() : 0L,
                v.getMaxDiscount(),
                v.getMinOrderAmount() != null ? v.getMinOrderAmount() : 0L,
                v.getUsageLimit() != null ? v.getUsageLimit() : 0,
                v.getUsedCount() != null ? v.getUsedCount() : 0,
                expires,
                Boolean.TRUE.equals(v.getActive()),
                isExpired);
    }
}
