package vn.simmen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.Wishlist;

public interface WishlistRepository extends JpaRepository<Wishlist, Integer> {

    @EntityGraph(attributePaths = { "product", "product.category" })
    Page<Wishlist> findByUser_UserIdOrderByCreatedAtDesc(Integer userId, Pageable pageable);

    Optional<Wishlist> findByUser_UserIdAndProduct_ProductId(Integer userId, Integer productId);

    @Query("SELECT w.product.productId FROM Wishlist w WHERE w.user.userId = :userId")
    List<Integer> findProductIdsByUserId(@Param("userId") Integer userId);

    void deleteByUser_UserIdAndProduct_ProductId(Integer userId, Integer productId);
}
