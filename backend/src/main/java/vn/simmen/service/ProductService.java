package vn.simmen.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import vn.simmen.config.CacheConfig;
import vn.simmen.dto.ProductForm;
import vn.simmen.entity.Category;
import vn.simmen.entity.Product;
import vn.simmen.entity.ProductImage;
import vn.simmen.entity.ProductVariant;
import vn.simmen.repository.CategoryRepository;
import vn.simmen.repository.OrderDetailRepository;
import vn.simmen.repository.ProductImageRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.ProductVariantRepository;
import vn.simmen.util.PaginationUtils;
import vn.simmen.util.WebAssetUtils;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final FileStorageService fileStorageService;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final InventoryService inventoryService;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          FileStorageService fileStorageService,
                          ProductVariantRepository variantRepository,
                          ProductImageRepository imageRepository,
                          OrderDetailRepository orderDetailRepository,
                          InventoryService inventoryService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.fileStorageService = fileStorageService;
        this.variantRepository = variantRepository;
        this.imageRepository = imageRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.inventoryService = inventoryService;
    }

    @Cacheable(value = CacheConfig.CACHE_HOME_CATALOG, key = "'newest'")
    public List<Product> getNewestProducts() {
        return productRepository.findTop8ByActiveTrueOrderByCreatedAtDescProductIdDesc();
    }

    @Cacheable(value = CacheConfig.CACHE_HOME_CATALOG, key = "'categoryCovers'")
    public Map<Integer, String> getCategoryCoverImages() {
        Map<Integer, String> covers = new LinkedHashMap<>();
        for (Object[] row : productRepository.findCoverImagesByCategory()) {
            if (row != null && row.length >= 2 && row[0] instanceof Integer catId && row[1] instanceof String img) {
                covers.put(catId, WebAssetUtils.resolveAssetSrc(img));
            }
        }
        return Map.copyOf(covers);
    }

    @Cacheable(value = CacheConfig.CACHE_HOME_CATALOG, key = "'bestSelling:' + #limit")
    public List<Product> getBestSellingProducts(int limit) {
        List<Integer> ids = productRepository.findBestSellingProductIds(limit);
        if (ids.isEmpty()) {
            return List.of();
        }
        List<Product> fetched = productRepository.findAllByProductIdIn(ids);
        Map<Integer, Product> byId = new HashMap<>();
        for (Product p : fetched) {
            byId.put(p.getProductId(), p);
        }
        List<Product> ordered = new ArrayList<>();
        for (Integer id : ids) {
            Product p = byId.get(id);
            if (p != null) {
                ordered.add(p);
            }
        }
        return ordered;
    }

    public Page<Product> searchProducts(Integer categoryId, String keyword, String sortKey, int page, int pageSize) {
        return searchProducts(categoryId, keyword, null, null, null, sortKey, page, pageSize);
    }

    public Page<Product> searchProducts(
            Integer categoryId,
            String keyword,
            Long minPrice,
            Long maxPrice,
            String size,
            String sortKey,
            int page,
            int pageSize) {
        Sort sort = resolveSort(sortKey);
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        long safeMin = (minPrice != null && minPrice >= 0) ? minPrice : 0L;
        long safeMax = (maxPrice != null && maxPrice >= safeMin) ? maxPrice : Long.MAX_VALUE;
        String cleanSize = (size != null && !size.isBlank()) ? size.trim().toUpperCase() : null;

        return PaginationUtils.fetchClampedPage(
                page, pageSize, sort,
                pageable -> queryPage(categoryId, cleanKeyword, safeMin, safeMax, cleanSize, pageable));
    }

    private Page<Product> queryPage(
            Integer categoryId,
            String cleanKeyword,
            long minPrice,
            long maxPrice,
            String cleanSize,
            Pageable pageable) {
        boolean hasCategory = categoryId != null && categoryId > 0;
        String pattern = PaginationUtils.escapeLikePattern(cleanKeyword);
        String sizePattern = (cleanSize != null) ? "%," + cleanSize + ",%" : null;

        if (hasCategory) {
            return productRepository.searchActiveFilteredByCategory(
                    categoryId, minPrice, maxPrice, sizePattern, pattern, pageable);
        }
        return productRepository.searchActiveFilteredAll(
                minPrice, maxPrice, sizePattern, pattern, pageable);
    }

    private Sort resolveSort(String sortKey) {
        if ("price_asc".equals(sortKey)) {
            return Sort.by(Sort.Order.asc("price"), Sort.Order.desc("productId"));
        }
        if ("price_desc".equals(sortKey)) {
            return Sort.by(Sort.Order.desc("price"), Sort.Order.desc("productId"));
        }
        return Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("productId"));
    }

    /**
     * Returns canonical storefront filter sizes, keeping standard apparel order first
     * while surfacing any additional active variant sizes created in Admin.
     */
    public List<String> getAvailableSizes() {
        List<String> ordered = new ArrayList<>(List.of("M", "L", "XL", "XXL"));
        for (String raw : variantRepository.findDistinctActiveSizes()) {
            if (raw == null) {
                continue;
            }
            String normalized = raw.trim().toUpperCase(java.util.Locale.ROOT);
            if (normalized.matches("^[A-Z0-9-]{1,10}$") && !ordered.contains(normalized)) {
                ordered.add(normalized);
            }
        }
        return List.copyOf(ordered);
    }

    public Optional<Product> getActiveProductById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        return productRepository.findByProductIdAndActiveTrue(id);
    }

    @Cacheable(value = CacheConfig.CACHE_HOME_CATALOG, key = "'related:' + #categoryId + ':' + #excludeProductId")
    public List<Product> getRelatedProducts(Integer categoryId, Integer excludeProductId) {
        if (categoryId == null || excludeProductId == null) {
            return List.of();
        }
        return productRepository
                .findTop4ByCategory_CategoryIdAndProductIdNotAndActiveTrueOrderByCreatedAtDescProductIdDesc(
                        categoryId, excludeProductId);
    }

    public Page<Product> searchProductsForAdmin(Integer categoryId, String keyword, boolean lowStockOnly,
                                              int page, int pageSize) {
        String pattern = PaginationUtils.escapeLikePattern(keyword);
        int maxStock = lowStockOnly ? StatsService.LOW_STOCK_THRESHOLD : Integer.MAX_VALUE;
        Sort sort = Sort.by(Sort.Order.desc("productId"));

        return PaginationUtils.fetchClampedPage(
                page, pageSize, sort,
                pageable -> (categoryId != null && categoryId > 0)
                        ? productRepository.searchAdminByCategory(categoryId, pattern, maxStock, pageable)
                        : productRepository.searchAdminAll(pattern, maxStock, pageable));
    }

    public Optional<Product> findByIdForAdmin(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        return productRepository.findWithCategoryByProductId(id);
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_HOME_CATALOG, CacheConfig.CACHE_CATEGORY_COUNTS }, allEntries = true)
    public Product saveProductFromAdmin(ProductForm form, MultipartFile imageFile) {
        Category category = categoryRepository.findById(form.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Danh mục sản phẩm không tồn tại."));

        Product product;
        String previousImage = null;
        if (form.getProductId() != null) {
            product = productRepository.findById(form.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm cần sửa."));
            previousImage = product.getImage();
        } else {
            product = new Product();
            product.setCreatedAt(LocalDateTime.now());
        }

        String replacedImagePath = null;
        if (imageFile != null && !imageFile.isEmpty()) {
            String storedPath = fileStorageService.storeProductImage(imageFile);
            scheduleRollbackImageCleanup(storedPath);
            product.setImage(storedPath);
            if (previousImage != null && !previousImage.equals(storedPath)) {
                replacedImagePath = previousImage;
            }
        } else if (form.getProductId() == null) {
            product.setImage("images_simmen/default.jpg");
        } else if (product.getImage() == null || product.getImage().isBlank()) {
            product.setImage(form.getExistingImage() != null && !form.getExistingImage().isBlank()
                    ? form.getExistingImage()
                    : "images_simmen/default.jpg");
        }

        product.setProductName(form.getProductName().trim());
        product.setCategory(category);
        product.setPrice(form.getPrice());
        product.setStock(form.getStock());
        product.setSizeList(normalizeSizeList(form.getSizeList()));
        product.setDescription(form.getDescription() != null ? form.getDescription().trim() : "");
        product.setActive(Boolean.TRUE.equals(form.getActive()));
        Product saved = productRepository.saveAndFlush(product);

        ensureInitialVariantsAndPrimaryImage(saved);
        if (replacedImagePath != null) {
            scheduleOrphanImageCleanup(replacedImagePath);
        }
        return saved;
    }

    public List<ProductVariant> getActiveVariants(Integer productId) {
        if (productId == null || productId <= 0) {
            return List.of();
        }
        return variantRepository.findByProduct_ProductIdAndActiveTrueOrderByVariantIdAsc(productId);
    }

    public List<ProductVariant> getAllVariantsForAdmin(Integer productId) {
        if (productId == null || productId <= 0) {
            return List.of();
        }
        return variantRepository.findByProduct_ProductIdOrderByVariantIdAsc(productId);
    }

    public List<ProductImage> getGalleryImages(Integer productId) {
        if (productId == null || productId <= 0) {
            return List.of();
        }
        return imageRepository.findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(productId);
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_HOME_CATALOG, CacheConfig.CACHE_CATEGORY_COUNTS }, allEntries = true)
    public void saveVariantFromAdmin(Integer productId, Integer variantId, String sku, String size,
                                     String colorName, String colorHex, int stock, Long priceOverride) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        String cleanSize = (size != null && !size.isBlank()) ? size.trim().toUpperCase() : "M";
        String cleanColor = (colorName != null && !colorName.isBlank()) ? colorName.trim() : "Mặc định";
        String cleanHex = (colorHex != null && colorHex.matches("^#[0-9A-Fa-f]{6}$")) ? colorHex : "#141216";
        int safeStock = Math.max(0, stock);

        ProductVariant variant;
        if (variantId != null) {
            variant = variantRepository.findById(variantId)
                    .filter(v -> v.getProduct().getProductId().equals(productId))
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy biến thể cần cập nhật."));
        } else {
            variant = new ProductVariant();
            variant.setProduct(product);
            variant.setActive(Boolean.TRUE);
        }

        String cleanSku = (sku != null && !sku.isBlank())
                ? sku.trim().toUpperCase()
                : String.format("SM-%03d-%s-%d", productId, cleanSize, System.currentTimeMillis() % 10000);
        boolean duplicateSku = (variant.getVariantId() == null)
                ? variantRepository.existsBySkuIgnoreCase(cleanSku)
                : variantRepository.existsBySkuIgnoreCaseAndVariantIdNot(cleanSku, variant.getVariantId());
        if (duplicateSku) {
            throw new IllegalArgumentException("Mã SKU \"" + cleanSku + "\" đã tồn tại.");
        }

        boolean duplicateCombo = (variant.getVariantId() == null)
                ? variantRepository.existsByProduct_ProductIdAndSizeIgnoreCaseAndColorNameIgnoreCase(
                        productId, cleanSize, cleanColor)
                : variantRepository.existsByProduct_ProductIdAndSizeIgnoreCaseAndColorNameIgnoreCaseAndVariantIdNot(
                        productId, cleanSize, cleanColor, variant.getVariantId());
        if (duplicateCombo) {
            throw new IllegalArgumentException(
                    "Biến thể size \"" + cleanSize + "\" màu \"" + cleanColor + "\" đã tồn tại cho sản phẩm này.");
        }

        variant.setSku(cleanSku);
        variant.setSize(cleanSize);
        variant.setColorName(cleanColor);
        variant.setColorHex(cleanHex);
        variant.setStock(safeStock);
        variant.setPriceOverride(priceOverride != null && priceOverride >= 0 ? priceOverride : null);
        variantRepository.saveAndFlush(variant);

        inventoryService.syncProductSummaryFromVariants(productId);
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_HOME_CATALOG, CacheConfig.CACHE_CATEGORY_COUNTS }, allEntries = true)
    public void updateVariantStock(Integer productId, Integer variantId, int stock, Long priceOverride, boolean active) {
        ProductVariant variant = variantRepository.findById(variantId)
                .filter(v -> v.getProduct().getProductId().equals(productId))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy biến thể."));
        variant.setStock(Math.max(0, stock));
        variant.setPriceOverride(priceOverride != null && priceOverride >= 0 ? priceOverride : null);
        variant.setActive(active);
        variantRepository.saveAndFlush(variant);
        inventoryService.syncProductSummaryFromVariants(productId);
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_HOME_CATALOG, CacheConfig.CACHE_CATEGORY_COUNTS }, allEntries = true)
    public void deleteOrDeactivateVariant(Integer productId, Integer variantId) {
        ProductVariant variant = variantRepository.findById(variantId)
                .filter(v -> v.getProduct().getProductId().equals(productId))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy biến thể."));
        if (orderDetailRepository.existsByVariant_VariantId(variantId)) {
            variant.setActive(Boolean.FALSE);
            variant.setStock(0);
            variantRepository.saveAndFlush(variant);
        } else {
            variantRepository.delete(variant);
            variantRepository.flush();
        }
        inventoryService.syncProductSummaryFromVariants(productId);
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_HOME_CATALOG, CacheConfig.CACHE_CATEGORY_COUNTS }, allEntries = true)
    public void addGalleryImage(Integer productId, MultipartFile imageFile, String altText, boolean setPrimary) {
        if (altText != null && altText.trim().length() > 150) {
            throw new IllegalArgumentException("Mô tả ảnh tối đa 150 ký tự.");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        String storedPath = fileStorageService.storeProductImage(imageFile);
        scheduleRollbackImageCleanup(storedPath);

        List<ProductImage> existing = imageRepository.findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(productId);
        if (setPrimary || existing.isEmpty()) {
            for (ProductImage img : existing) {
                img.setIsPrimary(Boolean.FALSE);
            }
            imageRepository.saveAll(existing);
            product.setImage(storedPath);
            productRepository.save(product);
        }

        String resolvedAlt = (altText != null && !altText.isBlank()) ? altText.trim() : product.getProductName();
        if (resolvedAlt != null && resolvedAlt.length() > 150) {
            resolvedAlt = resolvedAlt.substring(0, 150);
        }
        ProductImage added = new ProductImage();
        added.setProduct(product);
        added.setImageUrl(storedPath);
        added.setAltText(resolvedAlt);
        added.setSortOrder(existing.size());
        added.setIsPrimary(setPrimary || existing.isEmpty());
        imageRepository.save(added);
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_HOME_CATALOG, CacheConfig.CACHE_CATEGORY_COUNTS }, allEntries = true)
    public void setPrimaryGalleryImage(Integer productId, Integer imageId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        List<ProductImage> images = imageRepository.findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(productId);
        ProductImage chosen = null;
        for (ProductImage img : images) {
            boolean match = img.getImageId().equals(imageId);
            img.setIsPrimary(match);
            if (match) {
                chosen = img;
            }
        }
        if (chosen == null) {
            throw new IllegalArgumentException("Không tìm thấy ảnh trong thư viện.");
        }
        imageRepository.saveAll(images);
        product.setImage(chosen.getImageUrl());
        productRepository.save(product);
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_HOME_CATALOG, CacheConfig.CACHE_CATEGORY_COUNTS }, allEntries = true)
    public void deleteGalleryImage(Integer productId, Integer imageId) {
        List<ProductImage> images = imageRepository.findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(productId);
        ProductImage target = images.stream()
                .filter(img -> img.getImageId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy ảnh cần xóa."));
        String removedImageUrl = target.getImageUrl();
        boolean wasPrimary = Boolean.TRUE.equals(target.getIsPrimary());
        imageRepository.delete(target);
        imageRepository.flush();

        if (wasPrimary) {
            List<ProductImage> remaining = imageRepository.findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(productId);
            if (!remaining.isEmpty()) {
                ProductImage next = remaining.get(0);
                next.setIsPrimary(Boolean.TRUE);
                imageRepository.save(next);
                Product p = productRepository.findById(productId).orElse(null);
                if (p != null) {
                    p.setImage(next.getImageUrl());
                    productRepository.save(p);
                }
            }
        }
        if (removedImageUrl != null && !removedImageUrl.isBlank()) {
            scheduleOrphanImageCleanup(removedImageUrl);
        }
    }

    private void scheduleOrphanImageCleanup(String candidatePath) {
        if (candidatePath == null || candidatePath.isBlank()) {
            return;
        }
        if (productRepository.existsByImage(candidatePath) || imageRepository.existsByImageUrl(candidatePath)) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    fileStorageService.deleteIfManaged(candidatePath);
                }
            });
        } else {
            fileStorageService.deleteIfManaged(candidatePath);
        }
    }

    private void scheduleRollbackImageCleanup(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != TransactionSynchronization.STATUS_COMMITTED) {
                        fileStorageService.deleteIfManaged(storedPath);
                    }
                }
            });
        }
    }

    private void ensureInitialVariantsAndPrimaryImage(Product product) {
        Integer pid = product.getProductId();
        if (!variantRepository.existsByProduct_ProductId(pid)) {
            List<String> sizes = product.getSizes();
            int total = product.getStock() != null ? Math.max(0, product.getStock()) : 0;
            int count = sizes.size();
            int base = total / count;
            int rem = total % count;
            for (int i = 0; i < count; i++) {
                String s = sizes.get(i);
                ProductVariant v = new ProductVariant();
                v.setProduct(product);
                v.setSku(String.format("SM-%03d-%s-%d", pid, s, i + 1));
                v.setSize(s);
                v.setColorName("Mặc định");
                v.setColorHex("#141216");
                v.setStock(base + (i < rem ? 1 : 0));
                v.setActive(Boolean.TRUE);
                variantRepository.save(v);
            }
        } else if (!variantRepository.findByProduct_ProductIdAndActiveTrueOrderByVariantIdAsc(pid).isEmpty()) {
            inventoryService.syncProductSummaryFromVariants(pid);
        }
        List<ProductImage> imgs = imageRepository.findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(pid);
        if (imgs.isEmpty() && product.getImage() != null && !product.getImage().isBlank()) {
            ProductImage primary = new ProductImage();
            primary.setProduct(product);
            primary.setImageUrl(product.getImage());
            primary.setAltText(product.getProductName());
            primary.setSortOrder(0);
            primary.setIsPrimary(Boolean.TRUE);
            imageRepository.save(primary);
        }
    }

    @Transactional
    @CacheEvict(value = { CacheConfig.CACHE_HOME_CATALOG, CacheConfig.CACHE_CATEGORY_COUNTS }, allEntries = true)
    public boolean toggleProductActive(Integer id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        boolean nextActive = !Boolean.TRUE.equals(product.getActive());
        product.setActive(nextActive);
        productRepository.save(product);
        return nextActive;
    }

    private String normalizeSizeList(String raw) {
        if (raw == null || raw.isBlank()) {
            return "M,L,XL,XXL";
        }
        String[] parts = raw.split(",");
        List<String> cleaned = new ArrayList<>();
        for (String part : parts) {
            String s = part.trim().toUpperCase();
            if (!s.isEmpty() && !cleaned.contains(s)) {
                cleaned.add(s);
            }
        }
        return cleaned.isEmpty() ? "M,L,XL,XXL" : String.join(",", cleaned);
    }
}
