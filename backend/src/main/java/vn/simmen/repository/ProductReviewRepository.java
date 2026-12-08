package vn.simmen.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.ProductReview;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Integer> {

    @EntityGraph(attributePaths = { "user" })
    Page<ProductReview> findByProduct_ProductIdOrderByCreatedAtDescReviewIdDesc(Integer productId, Pageable pageable);

    @EntityGraph(attributePaths = { "user" })
    Page<ProductReview> findByProduct_ProductIdAndRatingOrderByCreatedAtDescReviewIdDesc(
            Integer productId, Integer rating, Pageable pageable);

    @Query("SELECT COALESCE(AVG(CAST(r.rating AS double)), 0.0), COUNT(r) FROM ProductReview r WHERE r.product.productId = :productId")
    List<Object[]> findReviewStatsByProductId(@Param("productId") Integer productId);

    @Query("SELECT r.rating, COUNT(r) FROM ProductReview r WHERE r.product.productId = :productId GROUP BY r.rating")
    List<Object[]> countRatingsByProductId(@Param("productId") Integer productId);

    @EntityGraph(attributePaths = { "product" })
    List<ProductReview> findByUser_UserIdOrderByCreatedAtDescReviewIdDesc(Integer userId);
}
