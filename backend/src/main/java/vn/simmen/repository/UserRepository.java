package vn.simmen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.User;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByUsername(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndUserIdNot(String email, Integer userId);

    @Query("""
            SELECT u FROM User u
            WHERE :pattern IS NULL
               OR LOWER(u.username) LIKE :pattern ESCAPE '!'
               OR LOWER(u.fullName) LIKE :pattern ESCAPE '!'
               OR LOWER(u.email) LIKE :pattern ESCAPE '!'
               OR LOWER(u.phone) LIKE :pattern ESCAPE '!'
            """)
    Page<User> searchAdminUsers(@Param("pattern") String pattern, Pageable pageable);

    long countByRole(Integer role);

    long countByRoleAndActiveTrue(Integer role);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE User u SET u.loyaltyPoints = u.loyaltyPoints + :delta WHERE u.userId = :userId")
    int addLoyaltyPoints(@Param("userId") Integer userId, @Param("delta") int delta);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE User u SET u.loyaltyPoints = u.loyaltyPoints - :cost WHERE u.userId = :userId AND u.loyaltyPoints >= :cost")
    int deductLoyaltyPointsIfEnough(@Param("userId") Integer userId, @Param("cost") int cost);
}
