package vn.simmen.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.config.CacheConfig;
import vn.simmen.dto.CategoryForm;
import vn.simmen.entity.Category;
import vn.simmen.repository.CategoryRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.util.PaginationUtils;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Cacheable("categories")
    public List<Category> getAllCategories() {
        return categoryRepository.findAllByOrderByCategoryIdAsc();
    }

    public Page<Category> searchCategoriesForAdmin(String keyword, int page, int pageSize) {
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);
        String pattern = PaginationUtils.escapeLikePattern(cleanKeyword);
        Sort sort = Sort.by(Sort.Order.asc("categoryId"));
        return PaginationUtils.fetchClampedPage(
                page, pageSize, sort,
                pageable -> categoryRepository.searchAdminCategories(pattern, pageable));
    }

    public Optional<Category> getCategoryById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        return categoryRepository.findById(id);
    }

    @Cacheable(value = CacheConfig.CACHE_CATEGORY_COUNTS, key = "'all'")
    public Map<Integer, Long> getProductCountsByCategory() {
        Map<Integer, Long> counts = new LinkedHashMap<>();
        for (Object[] row : categoryRepository.countProductsGroupedByCategory()) {
            Integer catId = (Integer) row[0];
            Number total = (Number) row[1];
            counts.put(catId, total != null ? total.longValue() : 0L);
        }
        return counts;
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_CATEGORIES, CacheConfig.CACHE_CATEGORY_COUNTS, CacheConfig.CACHE_HOME_CATALOG }, allEntries = true)
    public Category saveCategory(CategoryForm form) {
        String cleanName = form.getCategoryName() != null ? form.getCategoryName().trim() : "";
        String cleanDesc = form.getDescription() != null ? form.getDescription().trim() : "";
        if (cleanName.isEmpty()) {
            throw new IllegalArgumentException("Tên danh mục không được để trống.");
        }

        Category category;
        if (form.getCategoryId() != null) {
            if (categoryRepository.existsByCategoryNameIgnoreCaseAndCategoryIdNot(cleanName, form.getCategoryId())) {
                throw new IllegalArgumentException("Tên danh mục đã tồn tại.");
            }
            category = categoryRepository.findById(form.getCategoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy danh mục cần cập nhật."));
        } else {
            if (categoryRepository.existsByCategoryNameIgnoreCase(cleanName)) {
                throw new IllegalArgumentException("Tên danh mục đã tồn tại.");
            }
            category = new Category();
        }

        category.setCategoryName(cleanName);
        category.setDescription(cleanDesc);
        return categoryRepository.save(category);
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_CATEGORIES, CacheConfig.CACHE_CATEGORY_COUNTS, CacheConfig.CACHE_HOME_CATALOG }, allEntries = true)
    public void deleteCategory(Integer id) {
        if (id == null || !categoryRepository.existsById(id)) {
            throw new IllegalArgumentException("Không tìm thấy danh mục cần xóa.");
        }
        if (productRepository.countByCategory_CategoryId(id) > 0) {
            throw new IllegalStateException("Không thể xóa danh mục đang có sản phẩm thuộc về nó.");
        }
        categoryRepository.deleteById(id);
    }
}
