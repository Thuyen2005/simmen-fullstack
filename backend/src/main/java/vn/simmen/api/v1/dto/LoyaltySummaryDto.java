package vn.simmen.api.v1.dto;

import java.util.List;

public record LoyaltySummaryDto(
        int loyaltyPoints,
        String loyaltyTier,
        int pointsToRedeemVoucher,
        long redeemVoucherAmount,
        long redeemVoucherMinOrder,
        boolean canRedeem,
        List<LoyaltyTransactionDto> transactions) {
}
