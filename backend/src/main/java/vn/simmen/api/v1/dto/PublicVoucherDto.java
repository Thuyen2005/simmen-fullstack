package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.Voucher;

public record PublicVoucherDto(
        Integer voucherId,
        String code,
        String discountType,
        Long discountValue,
        Long maxDiscount,
        Long minOrderAmount,
        Integer usageLimit,
        Integer usedCount,
        LocalDateTime expiresAt) {

    public static PublicVoucherDto from(Voucher v) {
        return new PublicVoucherDto(
                v.getVoucherId(),
                v.getCode(),
                v.getDiscountType(),
                v.getDiscountValue(),
                v.getMaxDiscount(),
                v.getMinOrderAmount(),
                v.getUsageLimit(),
                v.getUsedCount(),
                v.getExpiresAt());
    }
}
