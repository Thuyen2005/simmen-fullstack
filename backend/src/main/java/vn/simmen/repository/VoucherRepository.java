package vn.simmen.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.Voucher;

public interface VoucherRepository extends JpaRepository<Voucher, Integer> {

    Optional<Voucher> findByCodeIgnoreCase(String code);

    @Query("""
            SELECT v FROM Voucher v
            WHERE :pattern IS NULL
               OR LOWER(v.code) LIKE :pattern ESCAPE '!'
               OR LOWER(v.discountType) LIKE :pattern ESCAPE '!'
            """)
    Page<Voucher> searchAdminVouchers(@Param("pattern") String pattern, Pageable pageable);

    @Query("SELECT v FROM Voucher v WHERE v.active = true AND UPPER(v.code) NOT LIKE :excludedPattern ORDER BY v.voucherId DESC")
    List<Voucher> findActivePublicVouchers(@Param("excludedPattern") String excludedPattern);

    boolean existsByCodeIgnoreCaseAndVoucherIdNot(String code, Integer voucherId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Voucher v SET v.usedCount = v.usedCount + 1 WHERE v.voucherId = :voucherId AND v.usedCount < v.usageLimit AND v.active = true AND (v.expiresAt IS NULL OR v.expiresAt > :now)")
    int incrementUsageIfAvailable(@Param("voucherId") Integer voucherId, @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Voucher v SET v.usedCount = v.usedCount - 1 WHERE UPPER(v.code) = UPPER(:code) AND v.usedCount > 0")
    int decrementUsageByCode(@Param("code") String code);
}
