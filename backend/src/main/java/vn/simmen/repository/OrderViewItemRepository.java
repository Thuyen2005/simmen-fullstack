package vn.simmen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import vn.simmen.entity.OrderViewItem;

public interface OrderViewItemRepository extends JpaRepository<OrderViewItem, Integer> {

    List<OrderViewItem> findByOrderIdAndUserIdOrderByDetailIdAsc(Integer orderId, Integer userId);

    List<OrderViewItem> findByOrderIdOrderByDetailIdAsc(Integer orderId);
}
