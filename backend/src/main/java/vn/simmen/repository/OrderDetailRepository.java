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

    boolean existsByVariant_VariantId(Integer variantId);
}
