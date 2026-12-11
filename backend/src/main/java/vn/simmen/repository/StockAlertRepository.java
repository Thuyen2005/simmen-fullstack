package vn.simmen.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import vn.simmen.entity.StockAlert;

public interface StockAlertRepository extends JpaRepository<StockAlert, Long> {

    List<StockAlert> findByProductIdAndEmailAndStatusOrderByAlertIdDesc(
            Integer productId,
            String email,
            String status);

    List<StockAlert> findByProductIdAndStatusOrderByAlertIdDesc(
            Integer productId,
            String status);

    Page<StockAlert> findByStatusOrderByCreatedAtDescAlertIdDesc(
            String status,
            Pageable pageable);

    Page<StockAlert> findAllByOrderByCreatedAtDescAlertIdDesc(Pageable pageable);

    long countByStatus(String status);
}
