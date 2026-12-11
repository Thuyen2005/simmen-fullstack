package vn.simmen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import vn.simmen.entity.StockAlert;

public interface StockAlertRepository extends JpaRepository<StockAlert, Long> {

    List<StockAlert> findByProductIdAndEmailAndStatusOrderByAlertIdDesc(
            Integer productId,
            String email,
            String status);
}
