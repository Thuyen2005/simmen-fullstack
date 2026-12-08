package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.LoyaltyTransaction;

public record LoyaltyTransactionDto(
        Integer txId,
        Integer orderId,
        Integer pointsDelta,
        String reason,
        LocalDateTime createdAt) {

    public static LoyaltyTransactionDto from(LoyaltyTransaction tx) {
        return new LoyaltyTransactionDto(
                tx.getTxId(),
                tx.getOrderId(),
                tx.getPointsDelta(),
                tx.getReason(),
                tx.getCreatedAt());
    }
}
