package vn.simmen.api.v1;

import java.time.Duration;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.api.v1.dto.ProductSummaryDto;
import vn.simmen.api.v1.dto.PublicVoucherDto;
import vn.simmen.api.v1.dto.VoucherCheckDto;
import vn.simmen.entity.Wishlist;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.CartService;
import vn.simmen.service.OrderService;
import vn.simmen.service.VoucherService;
import vn.simmen.service.VoucherService.VoucherValidationResult;
import vn.simmen.service.WishlistService;
import vn.simmen.util.PaginationUtils;

@RestController
@RequestMapping("/api/v1")
public class V1VoucherWishlistController {

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 48;

    private final VoucherService voucherService;
    private final WishlistService wishlistService;
    private final CartService cartService;
    private final OrderService orderService;

    public V1VoucherWishlistController(VoucherService voucherService,
                                       WishlistService wishlistService,
                                       CartService cartService,
                                       OrderService orderService) {
        this.voucherService = voucherService;
        this.wishlistService = wishlistService;
        this.cartService = cartService;
        this.orderService = orderService;
    }

    public record WishlistToggleResponse(
            boolean inWishlist,
            int totalCount,
            String message) {
    }

    @GetMapping("/vouchers")
    public ResponseEntity<ApiResponse<List<PublicVoucherDto>>> getPublicVouchers() {
        List<PublicVoucherDto> vouchers = voucherService.getPublicVouchers().stream()
                .map(PublicVoucherDto::from)
                .toList();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic())
                .body(ApiResponse.ok(vouchers));
    }

    @GetMapping("/vouchers/validate")
    public ResponseEntity<ApiResponse<VoucherCheckDto>> validateVoucher(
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
        VoucherCheckDto dto = new VoucherCheckDto(
                res.valid(),
                res.code(),
                discount,
                shippingFee,
                finalTotal,
                res.message());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(res.message(), dto));
    }

    @GetMapping("/wishlist")
    public ResponseEntity<ApiResponse<PageResponse<ProductSummaryDto>>> getWishlist(
            @AuthenticationPrincipal SimmenUserDetails principal,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_PAGE_SIZE)) : DEFAULT_PAGE_SIZE;

        Page<Wishlist> wishlistPage = wishlistService.getUserWishlist(principal.getUserId(), page, size);
        PageResponse<ProductSummaryDto> response = PageResponse.from(
                wishlistPage,
                w -> ProductSummaryDto.from(w.getProduct()));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(response));
    }

    @PostMapping("/wishlist/toggle/{productId}")
    public ResponseEntity<ApiResponse<WishlistToggleResponse>> toggleWishlist(
            @PathVariable("productId") Integer productId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean added = wishlistService.toggleWishlist(principal.getUserId(), productId);
        int totalCount = wishlistService.getWishlistProductIds(principal.getUserId()).size();
        String msg = added ? "Đã thêm vào danh sách yêu thích." : "Đã bỏ khỏi danh sách yêu thích.";
        return ResponseEntity.ok(ApiResponse.ok(msg, new WishlistToggleResponse(added, totalCount, msg)));
    }

    @DeleteMapping("/wishlist/{productId}")
    public ResponseEntity<ApiResponse<Void>> removeFromWishlist(
            @PathVariable("productId") Integer productId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        wishlistService.removeFromWishlist(principal.getUserId(), productId);
        return ResponseEntity.ok(ApiResponse.ok("Đã bỏ khỏi danh sách yêu thích.", null));
    }
}
