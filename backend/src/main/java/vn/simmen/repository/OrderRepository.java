package vn.simmen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Integer> {

    Page<Order> findByUser_UserIdOrderByOrderDateDescOrderIdDesc(Integer userId, Pageable pageable);

    Page<Order> findByUser_UserIdAndStatusOrderByOrderDateDescOrderIdDesc(Integer userId, Integer status, Pageable pageable);

    @EntityGraph(attributePaths = { "user", "details", "details.product", "details.variant" })
    Optional<Order> findWithDetailsByOrderId(Integer orderId);

    @EntityGraph(attributePaths = { "user", "details", "details.product", "details.variant" })
    Optional<Order> findByOrderIdAndUser_UserId(Integer orderId, Integer userId);

    @EntityGraph(attributePaths = { "user" })
    Optional<Order> findHeaderByOrderId(Integer orderId);

    @EntityGraph(attributePaths = { "user" })
    Optional<Order> findHeaderByOrderIdAndUser_UserId(Integer orderId, Integer userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Order o
               SET o.status = 3,
                   o.paymentStatus = CASE WHEN o.paymentStatus = 'PENDING' THEN 'CANCELLED' ELSE o.paymentStatus END
             WHERE o.orderId = :orderId
               AND o.user.userId = :userId
               AND o.status = 0
               AND (o.paymentStatus IS NULL OR UPPER(o.paymentStatus) <> 'PAID')
            """)
    int cancelPendingOrderByOwner(@Param("orderId") Integer orderId, @Param("userId") Integer userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Order o
               SET o.status = 3,
                   o.paymentStatus = CASE WHEN o.paymentStatus = 'PENDING' THEN 'CANCELLED' ELSE o.paymentStatus END
             WHERE o.orderId = :orderId
               AND o.status = :expectedStatus
            """)
    int cancelOrderByAdminIfMatches(@Param("orderId") Integer orderId, @Param("expectedStatus") Integer expectedStatus);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Order o SET o.status = :newStatus WHERE o.orderId = :orderId AND o.status = :expectedStatus")
    int updateStatusIfMatches(@Param("orderId") Integer orderId,
                              @Param("expectedStatus") Integer expectedStatus,
                              @Param("newStatus") Integer newStatus);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Order o SET o.paymentStatus = :paymentStatus WHERE o.orderId = :orderId AND o.status = 0 AND o.paymentStatus = 'PENDING'")
    int updatePaymentStatus(@Param("orderId") Integer orderId, @Param("paymentStatus") String paymentStatus);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Order o
               SET o.paymentStatus = 'PAID'
             WHERE o.orderId = :orderId
               AND o.status <> 3
               AND (o.paymentStatus IS NULL OR UPPER(o.paymentStatus) <> 'PAID')
            """)
    int updatePaymentStatusByAdmin(@Param("orderId") Integer orderId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Order o SET o.status = 3, o.paymentStatus = 'EXPIRED' WHERE o.orderId = :orderId AND o.status = 0 AND o.paymentStatus = 'PENDING'")
    int cancelExpiredOnlineOrder(@Param("orderId") Integer orderId);

    @EntityGraph(attributePaths = { "user" })
    @Query("""
            SELECT o FROM Order o
            LEFT JOIN o.user u
            WHERE (:status IS NULL OR o.status = :status)
              AND (:pattern IS NULL
                   OR CAST(o.orderId AS string) LIKE :pattern ESCAPE '!'
                   OR LOWER(o.receiverName) LIKE :pattern ESCAPE '!'
                   OR LOWER(o.receiverPhone) LIKE :pattern ESCAPE '!'
                   OR LOWER(u.username) LIKE :pattern ESCAPE '!')
            """)
    Page<Order> searchAdminOrders(@Param("status") Integer status,
                                  @Param("pattern") String pattern,
                                  Pageable pageable);

    @Query("SELECT o.status, COUNT(o) FROM Order o GROUP BY o.status")
    List<Object[]> countOrdersGroupedByStatus();

    @Query("SELECT o.status, COUNT(o) FROM Order o WHERE o.user.userId = :userId GROUP BY o.status")
    List<Object[]> countOrdersByUserGroupedByStatus(@Param("userId") Integer userId);
}
