package vn.simmen.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.http.HttpSession;
import vn.simmen.entity.Product;
import vn.simmen.entity.ProductVariant;
import vn.simmen.model.CartItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.ProductVariantRepository;

@Service
public class CartService {

    public static final String CART_SESSION_KEY = "SIMMEN_CART";
    public static final String CART_SYNC_NOTICES_SESSION_KEY = "SIMMEN_CART_SYNC_NOTICES";
    public static final int MAX_ITEM_QUANTITY = 1000;

    public enum CartResult {
        ADDED,
        UPDATED,
        CAPPED_TO_STOCK,
        OUT_OF_STOCK,
        REMOVED
    }

    private final ProductService productService;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;

    public CartService(ProductService productService,
                       ProductRepository productRepository,
                       ProductVariantRepository variantRepository) {
        this.productService = productService;
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
    }

    private Object sessionLock(HttpSession session) {
        return session != null ? WebUtils.getSessionMutex(session) : new Object();
    }

    public ShoppingCart getCart(HttpSession session, boolean create) {
        if (session == null) {
            return new ShoppingCart();
        }
        synchronized (WebUtils.getSessionMutex(session)) {
            Object attr = session.getAttribute(CART_SESSION_KEY);
            if (attr instanceof ShoppingCart cart) {
                return cart;
            }
            ShoppingCart fresh = new ShoppingCart();
            if (create) {
                session.setAttribute(CART_SESSION_KEY, fresh);
            }
            return fresh;
        }
    }

    public String resolveValidSize(Product p, String requestedSize) {
        List<String> allowed = p.getSizes();
        if (requestedSize != null && !requestedSize.isBlank()) {
            String candidate = requestedSize.trim().toUpperCase();
            for (String s : allowed) {
                if (s.equalsIgnoreCase(candidate)) {
                    return candidate;
                }
            }
        }
        return allowed.get(0);
    }

    public CartResult addItem(HttpSession session, Integer productId, String requestedSize, int quantity) {
        return addItem(session, productId, null, requestedSize, quantity);
    }

    public CartResult addItem(HttpSession session, Integer productId, Integer variantId, String requestedSize, int quantity) {
        if (productId == null || quantity <= 0) {
            return CartResult.OUT_OF_STOCK;
        }
        Optional<Product> opt = productService.getActiveProductById(productId);
        if (opt.isEmpty() || opt.get().getStock() == null || opt.get().getStock() <= 0) {
            return CartResult.OUT_OF_STOCK;
        }

        Product p = opt.get();
        List<ProductVariant> allVariants = variantRepository.findByProduct_ProductIdOrderByVariantIdAsc(productId);
        ProductVariant variant = resolveVariant(allVariants, variantId, requestedSize);

        String size;
        long effectivePrice;
        int availableStock;
        Integer resolvedVariantId = null;
        String sku = null;
        String colorName = null;
        String key;

        if (variant != null) {
            if (variant.getStock() == null || variant.getStock() <= 0) {
                return CartResult.OUT_OF_STOCK;
            }
            resolvedVariantId = variant.getVariantId();
            sku = variant.getSku();
            size = variant.getSize().toUpperCase();
            colorName = variant.getColorName();
            effectivePrice = variant.getEffectivePrice(p);
            availableStock = variant.getStock();
            key = computeItemKey(p.getProductId(), size, resolvedVariantId, allVariants);
        } else if (!allVariants.isEmpty()) {
            return CartResult.OUT_OF_STOCK;
        } else {
            size = resolveValidSize(p, requestedSize);
            effectivePrice = p.getPrice();
            availableStock = p.getStock();
            key = p.getProductId() + "_" + size;
        }

        if (session == null) {
            return CartResult.OUT_OF_STOCK;
        }
        synchronized (WebUtils.getSessionMutex(session)) {
            ShoppingCart cart = getCart(session, true);
            for (CartItem item : cart.getItems()) {
                boolean matchedByVariant = resolvedVariantId != null && resolvedVariantId.equals(item.getVariantId());
                if (item.getKey().equals(key) || matchedByVariant) {
                    item.setVariantId(resolvedVariantId);
                    item.setSku(sku);
                    item.setSize(size);
                    item.setColorName(colorName);
                    item.setItemKey(key);
                    item.setProductName(p.getProductName());
                    item.setImage(p.getImage());
                    item.setPrice(effectivePrice);
                    item.setStock(availableStock);

                    long desired = (long) item.getQuantity() + quantity;
                    long maxAllowed = Math.min((long) availableStock, (long) MAX_ITEM_QUANTITY);
                    boolean capped = desired > maxAllowed;
                    item.setQuantity((int) Math.max(1L, Math.min(maxAllowed, desired)));
                    session.setAttribute(CART_SESSION_KEY, cart);
                    return capped ? CartResult.CAPPED_TO_STOCK : CartResult.UPDATED;
                }
            }

            long maxAllowed = Math.min((long) availableStock, (long) MAX_ITEM_QUANTITY);
            boolean capped = (long) quantity > maxAllowed;
            int finalQty = (int) Math.max(1L, Math.min(maxAllowed, (long) quantity));
            cart.getItems().add(new CartItem(
                    p.getProductId(),
                    resolvedVariantId,
                    sku,
                    p.getProductName(),
                    p.getImage(),
                    size,
                    colorName,
                    key,
                    effectivePrice,
                    finalQty,
                    availableStock
            ));
            session.setAttribute(CART_SESSION_KEY, cart);
            return capped ? CartResult.CAPPED_TO_STOCK : CartResult.ADDED;
        }
    }

    public CartResult updateQuantity(HttpSession session, String key, int newQty) {
        if (key == null || key.isBlank() || session == null) {
            return CartResult.REMOVED;
        }
        synchronized (WebUtils.getSessionMutex(session)) {
            ShoppingCart cart = getCart(session, false);
            Iterator<CartItem> it = cart.getItems().iterator();
            while (it.hasNext()) {
                CartItem item = it.next();
                if (item.getKey().equals(key)) {
                    if (newQty <= 0) {
                        it.remove();
                        session.setAttribute(CART_SESSION_KEY, cart);
                        return CartResult.REMOVED;
                    }
                    Optional<Product> opt = productService.getActiveProductById(item.getProductId());
                    if (opt.isEmpty() || opt.get().getStock() == null || opt.get().getStock() <= 0) {
                        it.remove();
                        session.setAttribute(CART_SESSION_KEY, cart);
                        return CartResult.OUT_OF_STOCK;
                    }
                    Product p = opt.get();
                    List<ProductVariant> productVariants = variantRepository.findByProduct_ProductIdOrderByVariantIdAsc(p.getProductId());
                    ResolvedStockPrice sp = resolveItemStockAndPrice(p, item, productVariants);
                    if (sp.stock() <= 0) {
                        it.remove();
                        session.setAttribute(CART_SESSION_KEY, cart);
                        return CartResult.OUT_OF_STOCK;
                    }
                    item.setProductName(p.getProductName());
                    item.setImage(p.getImage());
                    item.setPrice(sp.price());
                    item.setStock(sp.stock());

                    int maxAllowed = Math.min(sp.stock(), MAX_ITEM_QUANTITY);
                    boolean capped = newQty > maxAllowed;
                    item.setQuantity(Math.max(1, Math.min(maxAllowed, newQty)));
                    session.setAttribute(CART_SESSION_KEY, cart);
                    return capped ? CartResult.CAPPED_TO_STOCK : CartResult.UPDATED;
                }
            }
            return CartResult.REMOVED;
        }
    }

    public void removeItem(HttpSession session, String key) {
        if (key == null || key.isBlank() || session == null) {
            return;
        }
        synchronized (WebUtils.getSessionMutex(session)) {
            ShoppingCart cart = getCart(session, false);
            cart.getItems().removeIf(item -> item.getKey().equals(key));
            session.setAttribute(CART_SESSION_KEY, cart);
        }
    }

    public void removeSelected(HttpSession session, List<String> keys) {
        if (keys == null || keys.isEmpty() || session == null) {
            return;
        }
        synchronized (WebUtils.getSessionMutex(session)) {
            ShoppingCart cart = getCart(session, false);
            cart.getItems().removeIf(item -> keys.contains(item.getKey()));
            session.setAttribute(CART_SESSION_KEY, cart);
        }
    }

    public void clear(HttpSession session) {
        if (session != null) {
            synchronized (WebUtils.getSessionMutex(session)) {
                session.removeAttribute(CART_SESSION_KEY);
            }
        }
    }

    public ShoppingCart syncCartWithDatabase(HttpSession session) {
        synchronized (sessionLock(session)) {
            ShoppingCart cart = getCart(session, false);
            if (cart.isEmpty()) {
                return cart;
            }
            Set<Integer> productIds = new LinkedHashSet<>();
            for (CartItem item : cart.getItems()) {
                if (item.getProductId() != null) {
                    productIds.add(item.getProductId());
                }
            }
            Map<Integer, Product> productsById = new HashMap<>();
            Map<Integer, List<ProductVariant>> variantsByProduct = new HashMap<>();
            if (!productIds.isEmpty()) {
                for (Product p : productRepository.findAllByProductIdIn(new ArrayList<>(productIds))) {
                    if (Boolean.TRUE.equals(p.getActive())) {
                        productsById.put(p.getProductId(), p);
                    }
                }
                for (ProductVariant v : variantRepository.findByProduct_ProductIdInOrderByVariantIdAsc(productIds)) {
                    Integer pid = v.getProduct().getProductId();
                    variantsByProduct.computeIfAbsent(pid, k -> new ArrayList<>()).add(v);
                }
            }

            List<String> syncNotices = new ArrayList<>();
            Iterator<CartItem> it = cart.getItems().iterator();
            while (it.hasNext()) {
                CartItem item = it.next();
                Product p = item.getProductId() != null ? productsById.get(item.getProductId()) : null;
                if (p == null || p.getStock() == null || p.getStock() <= 0) {
                    syncNotices.add("Đã gỡ \"" + item.getProductName() + "\" (Size " + item.getSize()
                            + ") khỏi giỏ hàng vì đã hết hàng hoặc ngừng kinh doanh.");
                    it.remove();
                } else {
                    List<ProductVariant> productVariants = variantsByProduct.getOrDefault(p.getProductId(), List.of());
                    ResolvedStockPrice sp = resolveItemStockAndPrice(p, item, productVariants);
                    if (sp.stock() <= 0) {
                        syncNotices.add("Đã gỡ \"" + p.getProductName() + "\" (Size " + item.getSize()
                                + ") khỏi giỏ hàng vì phiên bản này hiện đã hết hàng.");
                        it.remove();
                    } else {
                        item.setProductName(p.getProductName());
                        item.setImage(p.getImage());
                        item.setPrice(sp.price());
                        item.setStock(sp.stock());
                        if (item.getQuantity() > sp.stock()) {
                            int oldQty = item.getQuantity();
                            item.setQuantity(sp.stock());
                            syncNotices.add("Số lượng \"" + p.getProductName() + "\" (Size " + item.getSize()
                                    + ") đã được điều chỉnh từ " + oldQty + " xuống " + sp.stock() + " theo tồn kho còn lại.");
                        }
                    }
                }
            }
            if (session != null) {
                session.setAttribute(CART_SESSION_KEY, cart);
                if (!syncNotices.isEmpty()) {
                    session.setAttribute(CART_SYNC_NOTICES_SESSION_KEY, syncNotices);
                }
            }
            return cart;
        }
    }

    @SuppressWarnings("unchecked")
    public List<String> consumeSyncNotices(HttpSession session) {
        if (session == null) {
            return List.of();
        }
        synchronized (WebUtils.getSessionMutex(session)) {
            Object attr = session.getAttribute(CART_SYNC_NOTICES_SESSION_KEY);
            if (attr != null) {
                session.removeAttribute(CART_SYNC_NOTICES_SESSION_KEY);
            }
            if (attr instanceof List<?> rawList && !rawList.isEmpty()) {
                List<String> notices = new ArrayList<>();
                for (Object entry : rawList) {
                    if (entry instanceof String msg && !msg.isBlank()) {
                        notices.add(msg);
                    }
                }
                return notices;
            }
            return List.of();
        }
    }

    private ProductVariant resolveVariant(List<ProductVariant> allVariants, Integer variantId, String requestedSize) {
        if (allVariants == null || allVariants.isEmpty()) {
            return null;
        }
        List<ProductVariant> activeVariants = allVariants.stream()
                .filter(v -> Boolean.TRUE.equals(v.getActive()))
                .toList();
        if (activeVariants.isEmpty()) {
            return null;
        }
        if (variantId != null && variantId > 0) {
            for (ProductVariant v : activeVariants) {
                if (variantId.equals(v.getVariantId())) {
                    return v;
                }
            }
        }
        if (requestedSize != null && !requestedSize.isBlank()) {
            String trimmedSize = requestedSize.trim();
            ProductVariant firstSizeMatch = null;
            for (ProductVariant v : activeVariants) {
                if (v.getSize() != null && v.getSize().equalsIgnoreCase(trimmedSize)) {
                    if (v.getStock() != null && v.getStock() > 0) {
                        return v;
                    }
                    if (firstSizeMatch == null) {
                        firstSizeMatch = v;
                    }
                }
            }
            if (firstSizeMatch != null) {
                return firstSizeMatch;
            }
        }
        for (ProductVariant v : activeVariants) {
            if (v.getStock() != null && v.getStock() > 0) {
                return v;
            }
        }
        return activeVariants.get(0);
    }

    private record ResolvedStockPrice(int stock, long price) {
    }

    private ResolvedStockPrice resolveItemStockAndPrice(Product p, CartItem item, List<ProductVariant> productVariants) {
        if (item.getVariantId() != null) {
            for (ProductVariant v : productVariants) {
                if (Boolean.TRUE.equals(v.getActive()) && item.getVariantId().equals(v.getVariantId())) {
                    item.setSku(v.getSku());
                    item.setColorName(v.getColorName());
                    if (v.getSize() != null && !v.getSize().isBlank()) {
                        item.setSize(v.getSize().trim().toUpperCase());
                    }
                    item.setItemKey(computeItemKey(p.getProductId(), item.getSize(), v.getVariantId(), productVariants));
                    return new ResolvedStockPrice(v.getStock() != null ? v.getStock() : 0, v.getEffectivePrice(p));
                }
            }
            return new ResolvedStockPrice(0, p.getPrice());
        }
        String targetSize = item.getSize() != null ? item.getSize().trim() : "M";
        ProductVariant firstSizeMatch = null;
        for (ProductVariant v : productVariants) {
            if (Boolean.TRUE.equals(v.getActive()) && v.getSize() != null && v.getSize().equalsIgnoreCase(targetSize)) {
                if (v.getStock() != null && v.getStock() > 0) {
                    firstSizeMatch = v;
                    break;
                }
                if (firstSizeMatch == null) {
                    firstSizeMatch = v;
                }
            }
        }
        if (firstSizeMatch != null) {
            item.setVariantId(firstSizeMatch.getVariantId());
            item.setSku(firstSizeMatch.getSku());
            item.setColorName(firstSizeMatch.getColorName());
            String normalizedSize = firstSizeMatch.getSize() != null
                    ? firstSizeMatch.getSize().trim().toUpperCase()
                    : targetSize.toUpperCase();
            item.setSize(normalizedSize);
            item.setItemKey(computeItemKey(p.getProductId(), normalizedSize, firstSizeMatch.getVariantId(), productVariants));
            return new ResolvedStockPrice(firstSizeMatch.getStock() != null ? firstSizeMatch.getStock() : 0,
                    firstSizeMatch.getEffectivePrice(p));
        }
        if (!productVariants.isEmpty()) {
            return new ResolvedStockPrice(0, p.getPrice());
        }
        return new ResolvedStockPrice(p.getStock() != null ? p.getStock() : 0, p.getPrice());
    }

    private String computeItemKey(Integer productId, String size, Integer variantId, List<ProductVariant> allVariants) {
        String safeSize = (size != null && !size.isBlank()) ? size.trim().toUpperCase() : "M";
        if (variantId == null || allVariants == null || allVariants.isEmpty()) {
            return productId + "_" + safeSize;
        }
        long distinctColors = allVariants.stream()
                .filter(v -> Boolean.TRUE.equals(v.getActive()))
                .map(v -> v.getColorName() != null
                        ? v.getColorName().trim().toLowerCase(java.util.Locale.ROOT)
                        : "")
                .distinct()
                .count();
        return distinctColors > 1
                ? (productId + "_" + safeSize + "_v" + variantId)
                : (productId + "_" + safeSize);
    }
}
