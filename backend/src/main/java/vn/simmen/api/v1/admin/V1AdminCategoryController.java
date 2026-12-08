package vn.simmen.api.v1.admin;

import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.api.v1.dto.CategoryDto;
import vn.simmen.dto.CategoryForm;
import vn.simmen.entity.Category;
import vn.simmen.service.CategoryService;
import vn.simmen.service.ProductService;
import vn.simmen.util.PaginationUtils;
import vn.simmen.util.WebAssetUtils;

@RestController
@RequestMapping("/api/v1/admin/categories")
public class V1AdminCategoryController {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final CategoryService categoryService;
    private final ProductService productService;

    public V1AdminCategoryController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CategoryDto>>> listCategories(
            @RequestParam(name = "q", required = false) String qParam,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        String cleanKeyword = PaginationUtils.clampKeyword(qParam, 100);
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_PAGE_SIZE)) : DEFAULT_PAGE_SIZE;

        Page<Category> catPage = categoryService.searchCategoriesForAdmin(cleanKeyword, page, size);
        Map<Integer, Long> counts = categoryService.getProductCountsByCategory();
        Map<Integer, String> covers = productService.getCategoryCoverImages();
        String fallbackCover = WebAssetUtils.resolveAssetSrc(null);

        PageResponse<CategoryDto> mapped = PageResponse.from(
                catPage,
                c -> new CategoryDto(
                        c.getCategoryId(),
                        c.getCategoryName(),
                        c.getDescription(),
                        counts.getOrDefault(c.getCategoryId(), 0L),
                        covers.getOrDefault(c.getCategoryId(), fallbackCover)));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(mapped));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryDto>> createCategory(@Valid @RequestBody CategoryForm form) {
        form.setCategoryId(null);
        Category saved = categoryService.saveCategory(form);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã tạo danh mục mới.", toDto(saved)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryDto>> updateCategory(
            @PathVariable("id") Integer id,
            @Valid @RequestBody CategoryForm form) {
        categoryService.getCategoryById(id)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy danh mục #" + id + "."));
        form.setCategoryId(id);
        Category saved = categoryService.saveCategory(form);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã cập nhật danh mục.", toDto(saved)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable("id") Integer id) {
        categoryService.getCategoryById(id)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy danh mục #" + id + "."));
        categoryService.deleteCategory(id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã xóa danh mục.", null));
    }

    private CategoryDto toDto(Category c) {
        Map<Integer, Long> counts = categoryService.getProductCountsByCategory();
        Map<Integer, String> covers = productService.getCategoryCoverImages();
        return new CategoryDto(
                c.getCategoryId(),
                c.getCategoryName(),
                c.getDescription(),
                counts.getOrDefault(c.getCategoryId(), 0L),
                covers.getOrDefault(c.getCategoryId(), WebAssetUtils.resolveAssetSrc(null)));
    }
}
