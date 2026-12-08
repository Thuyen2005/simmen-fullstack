package vn.simmen.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.OrderDetail;

public interface OrderDetailRepository extends JpaRepository<OrderDetail, Integer> {

    @Query("SELECT d.order.orderId, COALESCE(SUM(d.quantity), 0) FROM OrderDetail d WHERE d.order.orderId IN :orderIds GROUP BY d.order.orderId")
    List<Object[]> sumQuantitiesByOrderIds(@Param("orderIds") List<Integer> orderIds);

    @Query("SELECT DISTINCT d.order.user.userId FROM OrderDetail d WHERE d.product.productId = :productId AND d.order.status = 2 AND d.order.user.userId IN :userIds")
    List<Integer> findVerifiedBuyerUserIds(@Param("productId") Integer productId, @Param("userIds") Collection<Integer> userIds);

    @Query("SELECT DISTINCT d.order.user.userId, d.product.productId FROM OrderDetail d WHERE d.order.status = 2 AND d.product.productId IN :productIds AND d.order.user.userId IN :userIds")
    List<Object[]> findVerifiedBuyerPairs(@Param("productIds") Collection<Integer> productIds, @Param("userIds") Collection<Integer> userIds);

    @Query("""
            SELECT d.product.productId, d.product.productName, d.product.image,
                   MAX(d.order.orderId), MAX(d.order.orderDate)
            FROM OrderDetail d
            WHERE d.order.user.userId = :userId
              AND d.order.status = 2
              AND d.product.active = true
            GROUP BY d.product.productId, d.product.productName, d.product.image
            ORDER BY MAX(d.order.orderDate) DESC
            """)
    List<Object[]> findCompletedOrderProductsByUserId(@Param("userId") Integer userId);

    boolean existsByVariant_VariantId(Integer variantId);
}
