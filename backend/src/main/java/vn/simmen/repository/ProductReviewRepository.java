package vn.simmen.repository;

import java.util.List;
import java.util.Optional;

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

    @EntityGraph(attributePaths = { "user" })
    Page<ProductReview> findByProduct_ProductIdAndHiddenFalseOrderByCreatedAtDescReviewIdDesc(
            Integer productId, Pageable pageable);

    @EntityGraph(attributePaths = { "user" })
    Page<ProductReview> findByProduct_ProductIdAndHiddenFalseAndRatingOrderByCreatedAtDescReviewIdDesc(
            Integer productId, Integer rating, Pageable pageable);

    @Query("SELECT COALESCE(AVG(CAST(r.rating AS double)), 0.0), COUNT(r) FROM ProductReview r WHERE r.product.productId = :productId AND r.hidden = false")
    List<Object[]> findReviewStatsByProductId(@Param("productId") Integer productId);

    @Query("SELECT r.rating, COUNT(r) FROM ProductReview r WHERE r.product.productId = :productId AND r.hidden = false GROUP BY r.rating")
    List<Object[]> countRatingsByProductId(@Param("productId") Integer productId);

    @EntityGraph(attributePaths = { "product" })
    List<ProductReview> findByUser_UserIdOrderByCreatedAtDescReviewIdDesc(Integer userId);

    @EntityGraph(attributePaths = { "user", "product" })
    @Query("""
            SELECT r FROM ProductReview r
            WHERE (:hidden IS NULL OR r.hidden = :hidden)
              AND (:rating IS NULL OR r.rating = :rating)
              AND (:pattern IS NULL
                   OR LOWER(r.product.productName) LIKE :pattern ESCAPE '!'
                   OR LOWER(r.user.fullName) LIKE :pattern ESCAPE '!'
                   OR LOWER(r.user.username) LIKE :pattern ESCAPE '!'
                   OR LOWER(r.comment) LIKE :pattern ESCAPE '!')
            """)
    Page<ProductReview> searchAdminReviews(
            @Param("hidden") Boolean hidden,
            @Param("rating") Integer rating,
            @Param("pattern") String pattern,
            Pageable pageable);

    long countByHiddenTrue();

    @EntityGraph(attributePaths = { "user", "product" })
    Optional<ProductReview> findWithDetailsByReviewId(Integer reviewId);
}
