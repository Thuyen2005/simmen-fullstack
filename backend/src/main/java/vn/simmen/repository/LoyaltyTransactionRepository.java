package vn.simmen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import vn.simmen.entity.LoyaltyTransaction;

public interface LoyaltyTransactionRepository extends JpaRepository<LoyaltyTransaction, Integer> {

    List<LoyaltyTransaction> findTop20ByUser_UserIdOrderByCreatedAtDescTxIdDesc(Integer userId);

    boolean existsByOrderIdAndPointsDeltaGreaterThan(Integer orderId, int minDelta);
}
