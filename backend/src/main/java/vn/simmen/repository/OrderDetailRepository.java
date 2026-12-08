package vn.simmen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.OrderDetail;

public interface OrderDetailRepository extends JpaRepository<OrderDetail, Integer> {

    @Query("SELECT d.order.orderId, COALESCE(SUM(d.quantity), 0) FROM OrderDetail d WHERE d.order.orderId IN :orderIds GROUP BY d.order.orderId")
    List<Object[]> sumQuantitiesByOrderIds(@Param("orderIds") List<Integer> orderIds);

    boolean existsByVariant_VariantId(Integer variantId);
}
