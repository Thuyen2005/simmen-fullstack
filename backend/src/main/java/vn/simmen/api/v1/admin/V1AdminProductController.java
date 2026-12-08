package vn.simmen.api.v1.admin;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import vn.simmen.api.v1.admin.dto.AdminProductDetailDto;
import vn.simmen.api.v1.admin.dto.AdminProductSummaryDto;
import vn.simmen.api.v1.admin.dto.AdminVariantDto;
import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.api.v1.dto.ProductImageDto;
import vn.simmen.dto.ProductForm;
import vn.simmen.dto.VariantForm;
import vn.simmen.dto.VariantStockUpdateRequest;
import vn.simmen.entity.Product;
import vn.simmen.service.ProductService;
import vn.simmen.service.StatsService;
import vn.simmen.util.PaginationUtils;

@RestController
@RequestMapping("/api/v1/admin/products")
public class V1AdminProductController {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final ProductService productService;

    public V1AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AdminProductSummaryDto>>> listProducts(
            @RequestParam(name = "categoryId", required = false) String categoryIdParam,
            @RequestParam(name = "q", required = false) String qParam,
            @RequestParam(name = "lowStock", required = false, defaultValue = "false") boolean lowStock,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        Integer categoryId = PaginationUtils.parsePositiveInt(categoryIdParam);
        String cleanKeyword = PaginationUtils.clampKeyword(qParam, 100);
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_PAGE_SIZE)) : DEFAULT_PAGE_SIZE;

        Page<Product> productPage = productService.searchProductsForAdmin(
                categoryId, cleanKeyword, lowStock, page, size);
        PageResponse<AdminProductSummaryDto> mapped = PageResponse.from(
                productPage,
                p -> AdminProductSummaryDto.from(p, StatsService.LOW_STOCK_THRESHOLD));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(mapped));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminProductDetailDto>> getProductDetail(@PathVariable("id") Integer id) {
        Product product = productService.findByIdForAdmin(id)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy sản phẩm #" + id + "."));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(buildDetailDto(product)));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AdminProductDetailDto>> createProductMultipart(
            @Valid @ModelAttribute ProductForm form,
            @RequestParam(name = "imageFile", required = false) MultipartFile imageFile) {
        form.setProductId(null);
        Product saved = productService.saveProductFromAdmin(form, imageFile);
        Product hydrated = productService.findByIdForAdmin(saved.getProductId()).orElse(saved);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã tạo sản phẩm mới.", buildDetailDto(hydrated)));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<AdminProductDetailDto>> createProductJson(
            @Valid @RequestBody ProductForm form) {
        form.setProductId(null);
        Product saved = productService.saveProductFromAdmin(form, null);
        Product hydrated = productService.findByIdForAdmin(saved.getProductId()).orElse(saved);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã tạo sản phẩm mới.", buildDetailDto(hydrated)));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AdminProductDetailDto>> updateProductMultipart(
            @PathVariable("id") Integer id,
            @Valid @ModelAttribute ProductForm form,
            @RequestParam(name = "imageFile", required = false) MultipartFile imageFile) {
        ensureProductExists(id);
        form.setProductId(id);
        Product saved = productService.saveProductFromAdmin(form, imageFile);
        Product hydrated = productService.findByIdForAdmin(saved.getProductId()).orElse(saved);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã cập nhật sản phẩm.", buildDetailDto(hydrated)));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<AdminProductDetailDto>> updateProductJson(
            @PathVariable("id") Integer id,
            @Valid @RequestBody ProductForm form) {
        ensureProductExists(id);
        form.setProductId(id);
        Product saved = productService.saveProductFromAdmin(form, null);
        Product hydrated = productService.findByIdForAdmin(saved.getProductId()).orElse(saved);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã cập nhật sản phẩm.", buildDetailDto(hydrated)));
    }

    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<ApiResponse<Map<String, Object>>> toggleActive(@PathVariable("id") Integer id) {
        ensureProductExists(id);
        boolean active = productService.toggleProductActive(id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(
                        active ? "Đã mở bán sản phẩm." : "Đã tạm ngừng bán sản phẩm.",
                        Map.of("productId", id, "active", active)));
    }

    @PostMapping("/{id}/variants")
    public ResponseEntity<ApiResponse<List<AdminVariantDto>>> createVariant(
            @PathVariable("id") Integer id,
            @Valid @RequestBody VariantForm form) {
        Product product = ensureProductExists(id);
        productService.saveVariantFromAdmin(
                id,
                null,
                form.getSku(),
                form.getSize(),
                form.getColorName(),
                form.getColorHex(),
                form.getStock(),
                form.getPriceOverride());
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã thêm biến thể mới.", loadVariantDtos(product)));
    }

    @PutMapping("/{id}/variants/{variantId}")
    public ResponseEntity<ApiResponse<List<AdminVariantDto>>> updateVariant(
            @PathVariable("id") Integer id,
            @PathVariable("variantId") Integer variantId,
            @Valid @RequestBody VariantStockUpdateRequest form) {
        Product product = ensureProductExists(id);
        productService.updateVariantStock(id, variantId, form.getStock(), form.getPriceOverride(), form.isActive());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã cập nhật biến thể.", loadVariantDtos(product)));
    }

    @DeleteMapping("/{id}/variants/{variantId}")
    public ResponseEntity<ApiResponse<List<AdminVariantDto>>> deleteVariant(
            @PathVariable("id") Integer id,
            @PathVariable("variantId") Integer variantId) {
        Product product = ensureProductExists(id);
        productService.deleteOrDeactivateVariant(id, variantId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã xóa hoặc ngừng bán biến thể.", loadVariantDtos(product)));
    }

    @PostMapping(path = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<ProductImageDto>>> addImage(
            @PathVariable("id") Integer id,
            @RequestParam("imageFile") MultipartFile imageFile,
            @RequestParam(name = "altText", required = false) String altText,
            @RequestParam(name = "setPrimary", defaultValue = "false") boolean setPrimary) {
        Product product = ensureProductExists(id);
        productService.addGalleryImage(id, imageFile, altText, setPrimary);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã thêm ảnh vào thư viện.", loadGalleryDtos(product)));
    }

    @PatchMapping("/{id}/images/{imageId}/primary")
    public ResponseEntity<ApiResponse<List<ProductImageDto>>> setPrimaryImage(
            @PathVariable("id") Integer id,
            @PathVariable("imageId") Integer imageId) {
        Product product = ensureProductExists(id);
        productService.setPrimaryGalleryImage(id, imageId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã đặt làm ảnh đại diện.", loadGalleryDtos(product)));
    }

    @DeleteMapping("/{id}/images/{imageId}")
    public ResponseEntity<ApiResponse<List<ProductImageDto>>> deleteImage(
            @PathVariable("id") Integer id,
            @PathVariable("imageId") Integer imageId) {
        Product product = ensureProductExists(id);
        productService.deleteGalleryImage(id, imageId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã xóa ảnh khỏi thư viện.", loadGalleryDtos(product)));
    }

    private Product ensureProductExists(Integer id) {
        return productService.findByIdForAdmin(id)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy sản phẩm #" + id + "."));
    }

    private List<AdminVariantDto> loadVariantDtos(Product product) {
        return productService.getAllVariantsForAdmin(product.getProductId()).stream()
                .map(v -> AdminVariantDto.from(v, product))
                .toList();
    }

    private List<ProductImageDto> loadGalleryDtos(Product product) {
        return productService.getGalleryImages(product.getProductId()).stream()
                .map(img -> ProductImageDto.from(img, product.getProductName()))
                .toList();
    }

    private AdminProductDetailDto buildDetailDto(Product product) {
        return AdminProductDetailDto.from(product, loadVariantDtos(product), loadGalleryDtos(product));
    }
}
