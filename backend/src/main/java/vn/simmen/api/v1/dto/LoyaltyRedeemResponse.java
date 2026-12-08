package vn.simmen.api.v1.dto;

public record LoyaltyRedeemResponse(
        PublicVoucherDto voucher,
        int remainingPoints,
        String loyaltyTier,
        String message) {
}
