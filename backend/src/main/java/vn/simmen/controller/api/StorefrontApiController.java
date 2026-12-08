package vn.simmen.controller.api;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;
import vn.simmen.entity.Product;
import vn.simmen.model.CartItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.CartService;
import vn.simmen.service.CartService.CartResult;
import vn.simmen.service.OrderService;
import vn.simmen.service.ProductService;
import vn.simmen.service.VoucherService;
import vn.simmen.service.VoucherService.VoucherValidationResult;
import vn.simmen.service.WishlistService;

@RestController
@RequestMapping("/api")
public class StorefrontApiController {

    public static final long FREESHIP_THRESHOLD = OrderService.FREE_SHIPPING_THRESHOLD;

    private final ProductService productService;
    private final CartService cartService;
    private final VoucherService voucherService;
    private final WishlistService wishlistService;
    private final OrderService orderService;

    public StorefrontApiController(ProductService productService,
                                   CartService cartService,
                                   VoucherService voucherService,
                                   WishlistService wishlistService,
                                   OrderService orderService) {
        this.productService = productService;
        this.cartService = cartService;
        this.voucherService = voucherService;
        this.wishlistService = wishlistService;
        this.orderService = orderService;
    }

    public record ProductSuggestDto(
            Integer productId,
            String productName,
            Long price,
            String image,
            String categoryName) {
    }

    public record VariantDto(
            Integer variantId,
            String sku,
            String size,
            String colorName,
            String colorHex,
            int stock,
            long effectivePrice) {
    }

    public record ProductQuickViewDto(
            Integer productId,
            String productName,
            Long price,
            Integer stock,
            List<String> sizes,
            String image,
            String description,
            String categoryName,
            List<VariantDto> variants) {
    }

    public record CartItemDto(
            String key,
            Integer productId,
            Integer variantId,
            String productName,
            String image,
            String size,
            String colorName,
            long price,
            int quantity,
            int stock,
            long subTotal) {
    }

    public record CartPayload(
            String status,
            String message,
            int totalItems,
            long totalAmount,
            long shippingFee,
            long freeshipThreshold,
            long remainingForFreeship,
            int freeshipPercent,
            List<CartItemDto> items,
            List<String> syncNotices) {
    }

    private static final int MAX_SUGGEST_QUERY_LENGTH = 100;

    @GetMapping("/products/suggest")
    public ResponseEntity<List<ProductSuggestDto>> suggestProducts(@RequestParam(name = "q", required = false) String query) {
        CacheControl cache = CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic();
        String trimmed = vn.simmen.util.PaginationUtils.clampKeyword(query, MAX_SUGGEST_QUERY_LENGTH);
        if (trimmed.isEmpty()) {
            return ResponseEntity.ok().cacheControl(cache).body(List.of());
        }
        List<ProductSuggestDto> results = productService.searchProducts(null, trimmed, "newest", 1, 6)
                .getContent()
                .stream()
                .map(p -> new ProductSuggestDto(
                        p.getProductId(),
                        p.getProductName(),
                        p.getPrice(),
                        p.getImage(),
                        p.getCategory() != null ? p.getCategory().getCategoryName() : ""))
                .toList();
        return ResponseEntity.ok().cacheControl(cache).body(results);
    }

    @GetMapping("/products/{id}/quick-view")
    public ResponseEntity<ProductQuickViewDto> quickView(@PathVariable("id") Integer id) {
        Optional<Product> opt = productService.getActiveProductById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Product p = opt.get();
        List<VariantDto> variantDtos = productService.getActiveVariants(p.getProductId()).stream()
                .map(v -> new VariantDto(
                        v.getVariantId(),
                        v.getSku(),
                        v.getSize(),
                        v.getColorName(),
                        v.getColorHex(),
                        v.getStock() != null ? v.getStock() : 0,
                        v.getEffectivePrice(p)))
                .toList();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic())
                .body(new ProductQuickViewDto(
                p.getProductId(),
                p.getProductName(),
                p.getPrice(),
                p.getStock(),
                p.getSizes(),
                p.getImage(),
                p.getDescription(),
                p.getCategory() != null ? p.getCategory().getCategoryName() : "",
                variantDtos));
    }

    @GetMapping("/cart")
    public CartPayload getCart(HttpSession session) {
        ShoppingCart cart = cartService.syncCartWithDatabase(session);
        return buildCartPayload("OK", "Đã đồng bộ giỏ hàng.", cart, session);
    }

    @PostMapping("/cart/add")
    public ResponseEntity<CartPayload> addToCart(
            @RequestParam(name = "productId") Integer productId,
            @RequestParam(name = "variantId", required = false) Integer variantId,
            @RequestParam(name = "size", required = false) String size,
            @RequestParam(name = "quantity", required = false, defaultValue = "1") int quantity,
            HttpSession session) {
        if (productId == null || productId <= 0 || quantity <= 0 || quantity > CartService.MAX_ITEM_QUANTITY) {
            ShoppingCart cart = cartService.getCart(session, false);
            return ResponseEntity.badRequest().body(
                    buildCartPayload("INVALID", "Số lượng hoặc sản phẩm không hợp lệ.", cart, session));
        }

        CartResult result = cartService.addItem(session, productId, variantId, size, quantity);
        ShoppingCart cart = cartService.getCart(session, false);
        String msg = switch (result) {
            case OUT_OF_STOCK -> "Sản phẩm hiện đã hết hàng hoặc ngừng kinh doanh.";
            case CAPPED_TO_STOCK -> "Đã thêm vào giỏ (giới hạn tối đa theo tồn kho hiện tại).";
            default -> "Đã thêm sản phẩm vào giỏ hàng.";
        };
        return ResponseEntity.ok(buildCartPayload(result.name(), msg, cart, session));
    }

    @PostMapping("/cart/update")
    public CartPayload updateCartItem(
            @RequestParam(name = "key") String key,
            @RequestParam(name = "quantity") int quantity,
            HttpSession session) {
        CartResult result = cartService.updateQuantity(session, key, quantity);
        ShoppingCart cart = cartService.getCart(session, false);
        String msg = switch (result) {
            case REMOVED -> "Đã xóa sản phẩm khỏi giỏ hàng.";
            case OUT_OF_STOCK -> "Sản phẩm đã hết hàng và được gỡ khỏi giỏ.";
            case CAPPED_TO_STOCK -> "Số lượng đã điều chỉnh tối đa theo tồn kho.";
            default -> "Đã cập nhật số lượng.";
        };
        return buildCartPayload(result.name(), msg, cart, session);
    }

    @PostMapping("/cart/remove")
    public CartPayload removeCartItem(
            @RequestParam(name = "key") String key,
            HttpSession session) {
        cartService.removeItem(session, key);
        ShoppingCart cart = cartService.getCart(session, false);
        return buildCartPayload("REMOVED", "Đã xóa sản phẩm khỏi giỏ hàng.", cart, session);
    }

    public record VoucherCheckDto(
            boolean valid,
            String code,
            long discountAmount,
            long shippingFee,
            long finalTotal,
            String message) {
    }

    public record WishlistToggleDto(boolean inWishlist, String message) {
    }

    @GetMapping("/vouchers/validate")
    public VoucherCheckDto validateVoucher(
            @RequestParam(name = "code", required = false) String code,
            @RequestParam(name = "subtotal", required = false, defaultValue = "0") long subtotal,
            HttpSession session) {
        String safeCode = code != null ? code.trim() : null;
        if (safeCode != null && safeCode.length() > 30) {
            safeCode = safeCode.substring(0, 30);
        }
        long clampedSubtotal = subtotal > 1_000_000_000_000L ? 1_000_000_000_000L : subtotal;
        long effectiveSubtotal = clampedSubtotal > 0
                ? clampedSubtotal
                : cartService.syncCartWithDatabase(session).getTotalAmount();
        long shippingFee = orderService.calculateShippingFee(effectiveSubtotal);
        VoucherValidationResult res = voucherService.validateAndCalculate(safeCode, effectiveSubtotal);
        long discount = res.valid() ? res.discountAmount() : 0L;
        long finalTotal = Math.max(0L, effectiveSubtotal - discount + shippingFee);
        return new VoucherCheckDto(res.valid(), res.code(), discount, shippingFee, finalTotal, res.message());
    }

    @PostMapping("/wishlist/toggle/{productId}")
    public ResponseEntity<WishlistToggleDto> toggleWishlist(
            @PathVariable("productId") Integer productId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new WishlistToggleDto(false, "Vui lòng đăng nhập để lưu sản phẩm yêu thích."));
        }
        try {
            boolean added = wishlistService.toggleWishlist(principal.getUserId(), productId);
            String msg = added ? "Đã thêm vào danh sách yêu thích." : "Đã bỏ khỏi danh sách yêu thích.";
            return ResponseEntity.ok(new WishlistToggleDto(added, msg));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new WishlistToggleDto(false, e.getMessage()));
        }
    }

    private CartPayload buildCartPayload(String status, String message, ShoppingCart cart, HttpSession session) {
        long total = cart.getTotalAmount();
        OrderService.ShippingSummary shipping = orderService.calculateShippingSummary(total);
        List<String> syncNotices = cartService.consumeSyncNotices(session);

        List<CartItemDto> itemDtos = cart.getItems().stream()
                .map(this::toItemDto)
                .toList();
        return new CartPayload(
                status,
                message,
                cart.getTotalItems(),
                total,
                shipping.shippingFee(),
                shipping.freeshipThreshold(),
                shipping.remainingForFreeship(),
                shipping.freeshipPercent(),
                itemDtos,
                syncNotices);
    }

    private CartItemDto toItemDto(CartItem item) {
        return new CartItemDto(
                item.getKey(),
                item.getProductId(),
                item.getVariantId(),
                item.getProductName(),
                item.getImage(),
                item.getSize(),
                item.getColorName(),
                item.getPrice(),
                item.getQuantity(),
                item.getStock(),
                item.getSubTotal());
    }
}
