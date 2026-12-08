package vn.simmen.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.config.CacheConfig;
import vn.simmen.entity.Order;
import vn.simmen.entity.OrderDetail;
import vn.simmen.entity.Product;
import vn.simmen.entity.ProductVariant;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.ProductVariantRepository;

/**
 * Shared transactional service for atomic stock deduction, order cancellation
 * restoration, and product-level summary synchronization from active variants.
 */
@Service
public class InventoryService {

    public record StockRestoreItem(Integer productId, Integer variantId, int quantity) {
    }

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final VoucherService voucherService;

    public InventoryService(ProductRepository productRepository,
                            ProductVariantRepository variantRepository,
                            VoucherService voucherService) {
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.voucherService = voucherService;
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public boolean deductVariantStock(Integer productId, Integer variantId, int quantity) {
        if (productId == null || !deductVariantStockWithoutSync(variantId, quantity)) {
            return false;
        }
        variantRepository.syncProductStockFromVariants(productId);
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public boolean deductVariantStockWithoutSync(Integer variantId, int quantity) {
        if (variantId == null || quantity <= 0) {
            return false;
        }
        return variantRepository.deductVariantStockIfAvailable(variantId, quantity) > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public void syncProductsStockFromVariants(Collection<Integer> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return;
        }
        Set<Integer> uniqueIds = new LinkedHashSet<>(productIds);
        for (Integer productId : uniqueIds) {
            if (productId != null) {
                variantRepository.syncProductStockFromVariants(productId);
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public boolean deductProductStock(Integer productId, int quantity) {
        if (productId == null || quantity <= 0) {
            return false;
        }
        return productRepository.deductStockIfAvailable(productId, quantity) > 0;
    }

    public List<StockRestoreItem> snapshotRestoreItems(Order order) {
        List<StockRestoreItem> restoreItems = new ArrayList<>();
        if (order == null || order.getDetails() == null) {
            return restoreItems;
        }
        for (OrderDetail detail : order.getDetails()) {
            if (detail.getProduct() != null && detail.getQuantity() != null && detail.getQuantity() > 0) {
                Integer variantId = detail.getVariant() != null ? detail.getVariant().getVariantId() : null;
                restoreItems.add(new StockRestoreItem(detail.getProduct().getProductId(), variantId, detail.getQuantity()));
            }
        }
        return restoreItems;
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public void restoreStockForItems(List<StockRestoreItem> restoreItems) {
        if (restoreItems == null || restoreItems.isEmpty()) {
            return;
        }
        // Match OrderService.placeOrder lock order: lock Products rows (ascending productId) BEFORE mutating ProductVariants
        List<Integer> lockProductIds = restoreItems.stream()
                .map(StockRestoreItem::productId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
        if (!lockProductIds.isEmpty()) {
            productRepository.findAllByProductIdInForUpdate(lockProductIds);
        }
        Set<Integer> syncedProductIds = new LinkedHashSet<>();
        for (StockRestoreItem item : restoreItems) {
            if (item.productId() == null || item.quantity() <= 0) {
                continue;
            }
            if (item.variantId() != null) {
                variantRepository.restoreVariantStock(item.variantId(), item.quantity());
                syncedProductIds.add(item.productId());
            } else {
                productRepository.restoreStock(item.productId(), item.quantity());
            }
        }
        for (Integer productId : syncedProductIds) {
            variantRepository.syncProductStockFromVariants(productId);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public void restoreStockAndVoucher(List<StockRestoreItem> restoreItems, String voucherCode) {
        restoreStockForItems(restoreItems);
        if (voucherCode != null && !voucherCode.isBlank()) {
            voucherService.releaseVoucherIfUsed(voucherCode);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public void restoreOrderStockAndVoucher(Order order) {
        if (order == null) {
            return;
        }
        restoreStockAndVoucher(snapshotRestoreItems(order), order.getVoucherCode());
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public void syncProductSummaryFromVariants(Integer productId) {
        if (productId == null) {
            return;
        }
        List<ProductVariant> active = variantRepository.findByProduct_ProductIdAndActiveTrueOrderByVariantIdAsc(productId);
        int sumStock = 0;
        List<String> sizes = new ArrayList<>();
        for (ProductVariant v : active) {
            sumStock += v.getStock() != null ? Math.max(0, v.getStock()) : 0;
            String sz = v.getSize() != null ? v.getSize().trim().toUpperCase() : "";
            if (!sz.isEmpty() && !sizes.contains(sz)) {
                sizes.add(sz);
            }
        }
        Product product = productRepository.findById(productId).orElse(null);
        if (product != null) {
            product.setStock(sumStock);
            if (!sizes.isEmpty()) {
                product.setSizeList(String.join(",", sizes));
            }
            productRepository.save(product);
        }
    }
}
