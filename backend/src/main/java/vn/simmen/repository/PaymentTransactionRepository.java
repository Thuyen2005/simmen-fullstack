package vn.simmen.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.PaymentTransaction;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Integer> {

    @EntityGraph(attributePaths = { "order", "order.user" })
    Optional<PaymentTransaction> findByOrder_OrderId(Integer orderId);

    @EntityGraph(attributePaths = { "order", "order.user" })
    Optional<PaymentTransaction> findByTxnRef(String txnRef);

    boolean existsByGatewayTransNoAndOrder_OrderIdNot(String gatewayTransNo, Integer orderId);

    List<PaymentTransaction> findByStatusAndExpiresAtBefore(String status, LocalDateTime cutoff);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE PaymentTransaction p
               SET p.status = 'PAID',
                   p.gatewayTransNo = :gwNo,
                   p.rawPayload = :payload,
                   p.paidAt = :paidAt
             WHERE p.txnRef = :txnRef
               AND p.status = 'PENDING'
               AND p.expiresAt > :paidAt
            """)
    int markPaidIfPending(@Param("txnRef") String txnRef,
                          @Param("gwNo") String gatewayTransNo,
                          @Param("payload") String rawPayload,
                          @Param("paidAt") LocalDateTime paidAt);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE PaymentTransaction p SET p.status = 'EXPIRED', p.rawPayload = :payload WHERE p.paymentTxId = :txId AND p.status = 'PENDING'")
    int markExpiredIfPending(@Param("txId") Integer txId, @Param("payload") String rawPayload);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE PaymentTransaction p SET p.status = 'CANCELLED', p.rawPayload = :payload WHERE p.order.orderId = :orderId AND p.status = 'PENDING'")
    int markCancelledIfPending(@Param("orderId") Integer orderId, @Param("payload") String rawPayload);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE PaymentTransaction p
               SET p.status = 'PAID',
                   p.gatewayTransNo = :gwNo,
                   p.rawPayload = :payload,
                   p.paidAt = :paidAt
             WHERE p.order.orderId = :orderId
               AND p.status <> 'PAID'
               AND p.status <> 'CANCELLED'
            """)
    int markPaidByAdmin(@Param("orderId") Integer orderId,
                        @Param("gwNo") String gatewayTransNo,
                        @Param("payload") String rawPayload,
                        @Param("paidAt") LocalDateTime paidAt);
}
