package vn.simmen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.UserAddress;

public interface UserAddressRepository extends JpaRepository<UserAddress, Integer> {

    List<UserAddress> findByUser_UserIdOrderByIsDefaultDescAddressIdDesc(Integer userId);

    Optional<UserAddress> findByAddressIdAndUser_UserId(Integer addressId, Integer userId);

    long countByUser_UserId(Integer userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE UserAddress a SET a.isDefault = false WHERE a.user.userId = :userId")
    void clearDefaultForUser(@Param("userId") Integer userId);
}
