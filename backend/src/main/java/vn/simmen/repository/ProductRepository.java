package vn.simmen.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import vn.simmen.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Integer> {

    @EntityGraph(attributePaths = "category")
    List<Product> findTop8ByActiveTrueOrderByCreatedAtDescProductIdDesc();

    @EntityGraph(attributePaths = "category")
    Optional<Product> findByProductIdAndActiveTrue(Integer productId);

    @EntityGraph(attributePaths = "category")
    List<Product> findTop4ByCategory_CategoryIdAndProductIdNotAndActiveTrueOrderByCreatedAtDescProductIdDesc(
            Integer categoryId, Integer excludeProductId);

    @EntityGraph(attributePaths = "category")
    List<Product> findAllByProductIdIn(List<Integer> productIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.productId IN :productIds ORDER BY p.productId ASC")
    List<Product> findAllByProductIdInForUpdate(@Param("productIds") Collection<Integer> productIds);

    boolean existsByImage(String image);

    @Query("""
            SELECT p.category.categoryId, p.image
            FROM Product p
            WHERE p.active = true
              AND p.productId IN (
                  SELECT MIN(p2.productId) FROM Product p2 WHERE p2.active = true GROUP BY p2.category.categoryId
              )
            """)
    List<Object[]> findCoverImagesByCategory();

    @Query(value = """
            SELECT TOP (:limit) p.productId
            FROM Products p
            LEFT JOIN OrderDetails od ON p.productId = od.productId
            LEFT JOIN Orders o ON od.orderId = o.orderId AND o.status = 2
            WHERE p.active = 1
            GROUP BY p.productId, p.createdAt
            ORDER BY ISNULL(SUM(od.quantity), 0) DESC, p.createdAt DESC, p.productId DESC
            """, nativeQuery = true)
    List<Integer> findBestSellingProductIds(@Param("limit") int limit);

    @EntityGraph(attributePaths = "category")
    Page<Product> findByActiveTrue(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT p FROM Product p
            WHERE p.active = true
              AND p.price >= :minPrice
              AND p.price <= :maxPrice
              AND (:sizePattern IS NULL OR CONCAT(',', UPPER(p.sizeList), ',') LIKE :sizePattern)
              AND (:pattern IS NULL
                   OR LOWER(p.productName) LIKE :pattern ESCAPE '!'
                   OR LOWER(p.description) LIKE :pattern ESCAPE '!'
                   OR LOWER(p.category.categoryName) LIKE :pattern ESCAPE '!')
            """)
    Page<Product> searchActiveFilteredAll(
            @Param("minPrice") long minPrice,
            @Param("maxPrice") long maxPrice,
            @Param("sizePattern") String sizePattern,
            @Param("pattern") String pattern,
            Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT p FROM Product p
            WHERE p.active = true
              AND p.category.categoryId = :categoryId
              AND p.price >= :minPrice
              AND p.price <= :maxPrice
              AND (:sizePattern IS NULL OR CONCAT(',', UPPER(p.sizeList), ',') LIKE :sizePattern)
              AND (:pattern IS NULL
                   OR LOWER(p.productName) LIKE :pattern ESCAPE '!'
                   OR LOWER(p.description) LIKE :pattern ESCAPE '!'
                   OR LOWER(p.category.categoryName) LIKE :pattern ESCAPE '!')
            """)
    Page<Product> searchActiveFilteredByCategory(
            @Param("categoryId") Integer categoryId,
            @Param("minPrice") long minPrice,
            @Param("maxPrice") long maxPrice,
            @Param("sizePattern") String sizePattern,
            @Param("pattern") String pattern,
            Pageable pageable);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Product p SET p.stock = p.stock - :qty WHERE p.productId = :productId AND p.active = true AND p.stock >= :qty")
    int deductStockIfAvailable(@Param("productId") Integer productId, @Param("qty") int qty);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Product p SET p.stock = p.stock + :qty WHERE p.productId = :productId")
    int restoreStock(@Param("productId") Integer productId, @Param("qty") int qty);

    @EntityGraph(attributePaths = "category")
    Optional<Product> findWithCategoryByProductId(Integer productId);

    @EntityGraph(attributePaths = "category")
    List<Product> findTop20ByActiveTrueAndStockLessThanEqualOrderByStockAscProductIdAsc(int threshold);

    long countByCategory_CategoryId(Integer categoryId);

    long countByActiveTrueAndStockLessThanEqual(int threshold);

    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT p FROM Product p
            WHERE p.stock <= :maxStock
              AND (:pattern IS NULL
                   OR LOWER(p.productName) LIKE :pattern ESCAPE '!'
                   OR LOWER(p.description) LIKE :pattern ESCAPE '!'
                   OR LOWER(p.category.categoryName) LIKE :pattern ESCAPE '!')
            """)
    Page<Product> searchAdminAll(@Param("pattern") String pattern,
                                 @Param("maxStock") int maxStock,
                                 Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT p FROM Product p
            WHERE p.category.categoryId = :categoryId
              AND p.stock <= :maxStock
              AND (:pattern IS NULL
                   OR LOWER(p.productName) LIKE :pattern ESCAPE '!'
                   OR LOWER(p.description) LIKE :pattern ESCAPE '!'
                   OR LOWER(p.category.categoryName) LIKE :pattern ESCAPE '!')
            """)
    Page<Product> searchAdminByCategory(@Param("categoryId") Integer categoryId,
                                        @Param("pattern") String pattern,
                                        @Param("maxStock") int maxStock,
                                        Pageable pageable);
}
