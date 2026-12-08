package vn.simmen.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.ProductVariant;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Integer> {

    @EntityGraph(attributePaths = "product")
    List<ProductVariant> findByProduct_ProductIdAndActiveTrueOrderByVariantIdAsc(Integer productId);

    @EntityGraph(attributePaths = "product")
    List<ProductVariant> findByProduct_ProductIdOrderByVariantIdAsc(Integer productId);

    @EntityGraph(attributePaths = "product")
    List<ProductVariant> findByProduct_ProductIdInOrderByVariantIdAsc(Collection<Integer> productIds);

    @EntityGraph(attributePaths = "product")
    Optional<ProductVariant> findFirstByProduct_ProductIdAndSizeIgnoreCaseAndActiveTrueOrderByVariantIdAsc(
            Integer productId, String size);

    boolean existsByProduct_ProductId(Integer productId);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndVariantIdNot(String sku, Integer variantId);

    boolean existsByProduct_ProductIdAndSizeIgnoreCaseAndColorNameIgnoreCase(
            Integer productId, String size, String colorName);

    boolean existsByProduct_ProductIdAndSizeIgnoreCaseAndColorNameIgnoreCaseAndVariantIdNot(
            Integer productId, String size, String colorName, Integer variantId);

    @Query("SELECT DISTINCT UPPER(v.size) FROM ProductVariant v WHERE v.active = true AND v.size IS NOT NULL")
    List<String> findDistinctActiveSizes();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE ProductVariant v SET v.stock = v.stock - :qty WHERE v.variantId = :variantId AND v.active = true AND v.stock >= :qty")
    int deductVariantStockIfAvailable(@Param("variantId") Integer variantId, @Param("qty") int qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE ProductVariant v SET v.stock = v.stock + :qty WHERE v.variantId = :variantId")
    int restoreVariantStock(@Param("variantId") Integer variantId, @Param("qty") int qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Product p SET p.stock = (SELECT COALESCE(SUM(v.stock), 0) FROM ProductVariant v WHERE v.product.productId = :productId AND v.active = true) WHERE p.productId = :productId")
    int syncProductStockFromVariants(@Param("productId") Integer productId);
}
