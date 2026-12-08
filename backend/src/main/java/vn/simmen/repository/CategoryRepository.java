package vn.simmen.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Integer> {
    List<Category> findAllByOrderByCategoryIdAsc();

    @Query("""
            SELECT c FROM Category c
            WHERE :pattern IS NULL
               OR LOWER(c.categoryName) LIKE :pattern ESCAPE '!'
               OR LOWER(COALESCE(c.description, '')) LIKE :pattern ESCAPE '!'
            """)
    Page<Category> searchAdminCategories(@Param("pattern") String pattern, Pageable pageable);

    @Query("SELECT c.categoryId, COUNT(p.productId) FROM Category c LEFT JOIN Product p ON p.category = c GROUP BY c.categoryId ORDER BY c.categoryId ASC")
    List<Object[]> countProductsGroupedByCategory();

    boolean existsByCategoryNameIgnoreCase(String categoryName);

    boolean existsByCategoryNameIgnoreCaseAndCategoryIdNot(String categoryName, Integer categoryId);
}
