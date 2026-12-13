package vn.simmen.api.v1;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.dto.CartAddRequest;
import vn.simmen.api.v1.dto.CartItemDto;
import vn.simmen.api.v1.dto.CartPayloadDto;
import vn.simmen.api.v1.dto.CartRemoveRequest;
import vn.simmen.api.v1.dto.CartUpdateRequest;
import vn.simmen.model.ShoppingCart;
import vn.simmen.service.CartService;
import vn.simmen.service.CartService.CartResult;
import vn.simmen.service.OrderService;

@RestController
@RequestMapping("/api/v1/cart")
public class V1CartController {

    private final CartService cartService;
    private final OrderService orderService;

    public V1CartController(CartService cartService, OrderService orderService) {
        this.cartService = cartService;
        this.orderService = orderService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CartPayloadDto>> getCart(HttpSession session) {
        ShoppingCart cart = cartService.syncCartWithDatabase(session);
        CartPayloadDto payload = buildCartPayload("OK", "Đã đồng bộ giỏ hàng.", cart, session);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(payload.message(), payload));
    }

    @PostMapping("/add")
    public ResponseEntity<ApiResponse<CartPayloadDto>> addToCart(
            @Valid @RequestBody CartAddRequest request,
            HttpSession session) {
        CartResult result = cartService.addItem(
                session,
                request.productId(),
                request.variantId(),
                request.size(),
                request.resolvedQuantity());
        ShoppingCart cart = cartService.getCart(session, false);
        String msg = switch (result) {
            case OUT_OF_STOCK -> "Sản phẩm hiện đã hết hàng hoặc ngừng kinh doanh.";
            case CAPPED_TO_STOCK -> "Đã thêm vào giỏ (giới hạn tối đa theo tồn kho hiện tại).";
            default -> "Đã thêm sản phẩm vào giỏ hàng.";
        };
        CartPayloadDto payload = buildCartPayload(result.name(), msg, cart, session);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, payload));
    }

    @PostMapping("/update")
    public ResponseEntity<ApiResponse<CartPayloadDto>> updateCartItem(
            @Valid @RequestBody CartUpdateRequest request,
            HttpSession session) {
        CartResult result = cartService.updateQuantity(session, request.key(), request.quantity());
        ShoppingCart cart = cartService.getCart(session, false);
        String msg = switch (result) {
            case REMOVED -> "Đã xóa sản phẩm khỏi giỏ hàng.";
            case OUT_OF_STOCK -> "Sản phẩm đã hết hàng và được gỡ khỏi giỏ.";
            case CAPPED_TO_STOCK -> "Số lượng đã điều chỉnh tối đa theo tồn kho.";
            default -> "Đã cập nhật số lượng.";
        };
        CartPayloadDto payload = buildCartPayload(result.name(), msg, cart, session);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, payload));
    }

    @PostMapping("/remove")
    public ResponseEntity<ApiResponse<CartPayloadDto>> removeCartItem(
            @Valid @RequestBody CartRemoveRequest request,
            HttpSession session) {
        cartService.removeItem(session, request.key());
        ShoppingCart cart = cartService.getCart(session, false);
        String msg = "Đã xóa sản phẩm khỏi giỏ hàng.";
        CartPayloadDto payload = buildCartPayload("REMOVED", msg, cart, session);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, payload));
    }

    @PostMapping("/clear")
    public ResponseEntity<ApiResponse<CartPayloadDto>> clearCart(HttpSession session) {
        cartService.clear(session);
        ShoppingCart cart = cartService.getCart(session, false);
        String msg = "Đã xóa toàn bộ sản phẩm trong giỏ hàng.";
        CartPayloadDto payload = buildCartPayload("CLEARED", msg, cart, session);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, payload));
    }

    private CartPayloadDto buildCartPayload(String status, String message, ShoppingCart cart, HttpSession session) {
        long total = cart.getTotalAmount();
        OrderService.ShippingSummary shipping = orderService.calculateShippingSummary(total);
        List<String> syncNotices = cartService.consumeSyncNotices(session);
        List<CartItemDto> itemDtos = cart.getItems().stream()
                .map(CartItemDto::from)
                .toList();
        return new CartPayloadDto(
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
}
