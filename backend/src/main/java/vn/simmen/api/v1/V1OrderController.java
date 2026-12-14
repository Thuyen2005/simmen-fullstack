package vn.simmen.api.v1;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import vn.simmen.api.v1.common.ApiConflictException;
import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.api.v1.dto.OrderDetailDto;
import vn.simmen.api.v1.dto.OrderHistoryPageResponse;
import vn.simmen.api.v1.dto.OrderSummaryDto;
import vn.simmen.api.v1.dto.OrderTrackDto;
import vn.simmen.api.v1.dto.ReorderResultDto;
import vn.simmen.dto.CheckoutRequest;
import vn.simmen.entity.Order;
import vn.simmen.entity.OrderViewItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.repository.OrderRepository;
import vn.simmen.repository.OrderViewItemRepository;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.CartService;
import vn.simmen.service.CartService.CartResult;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.OrderDetailData;
import vn.simmen.service.PaymentGatewayService;
import vn.simmen.util.PaginationUtils;

@RestController
@RequestMapping("/api/v1/orders")
public class V1OrderController {

    private static final int DEFAULT_PAGE_SIZE = 8;
    private static final int MAX_PAGE_SIZE = 50;

    private final OrderService orderService;
    private final CartService cartService;
    private final OrderRepository orderRepository;
    private final OrderViewItemRepository orderViewItemRepository;
    private final PaymentGatewayService paymentGatewayService;

    public V1OrderController(OrderService orderService,
                             CartService cartService,
                             OrderRepository orderRepository,
                             OrderViewItemRepository orderViewItemRepository,
                             PaymentGatewayService paymentGatewayService) {
        this.orderService = orderService;
        this.cartService = cartService;
        this.orderRepository = orderRepository;
        this.orderViewItemRepository = orderViewItemRepository;
        this.paymentGatewayService = paymentGatewayService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<OrderDetailDto>> placeOrder(
            @Valid @RequestBody CheckoutRequest request,
            @AuthenticationPrincipal SimmenUserDetails principal,
            HttpSession session) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if ("VNPAY".equalsIgnoreCase(request.getPaymentMethod())
                && !paymentGatewayService.isVnpayEnabled()
                && !paymentGatewayService.isSandboxConfirmEnabled()) {
            throw new ApiConflictException(
                    "Cổng thanh toán VNPay hiện chưa được kích hoạt. Vui lòng chọn VietQR 24/7 hoặc COD.");
        }
        ShoppingCart cart = cartService.syncCartWithDatabase(session);
        Order created = orderService.placeOrder(principal.getUserId(), cart, request);
        cartService.clear(session);

        OrderDetailData detailData = orderService.getCustomerOrderDetail(created.getOrderId(), principal.getUserId());
        OrderDetailDto dto = OrderDetailDto.from(detailData.order(), detailData.items());
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đặt hàng thành công!", dto));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<OrderHistoryPageResponse>> listOrders(
            @AuthenticationPrincipal SimmenUserDetails principal,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_PAGE_SIZE)) : DEFAULT_PAGE_SIZE;

        Page<Order> orderPage = orderService.getOrdersByUserAndStatus(principal.getUserId(), status, page, size);
        Map<Integer, Integer> quantities = orderService.getOrderQuantities(orderPage.getContent());
        Map<String, Long> statusCounts = orderService.getCustomerOrderStatusCounts(principal.getUserId());

        PageResponse<OrderSummaryDto> mappedPage = PageResponse.from(
                orderPage,
                order -> OrderSummaryDto.from(order, quantities.getOrDefault(order.getOrderId(), 0)));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(new OrderHistoryPageResponse(mappedPage, statusCounts)));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderDetailDto>> getOrderDetail(
            @PathVariable("orderId") Integer orderId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        OrderDetailData detailData = orderService.getCustomerOrderDetail(orderId, principal.getUserId());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(OrderDetailDto.from(detailData.order(), detailData.items())));
    }

    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<ApiResponse<OrderDetailDto>> cancelOrder(
            @PathVariable("orderId") Integer orderId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        orderService.cancelOrderByCustomer(orderId, principal.getUserId());
        OrderDetailData detailData = orderService.getCustomerOrderDetail(orderId, principal.getUserId());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(
                        "Đã hủy đơn hàng #" + orderId + ".",
                        OrderDetailDto.from(detailData.order(), detailData.items())));
    }

    @PostMapping("/{orderId}/reorder")
    public ResponseEntity<ApiResponse<ReorderResultDto>> reorder(
            @PathVariable("orderId") Integer orderId,
            @AuthenticationPrincipal SimmenUserDetails principal,
            HttpSession session) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        OrderDetailData detailData = orderService.getCustomerOrderDetail(orderId, principal.getUserId());
        int addedItems = 0;
        int skippedItems = 0;
        List<String> warnings = new ArrayList<>();

        for (OrderViewItem item : detailData.items()) {
            int qty = item.getQuantity() != null ? item.getQuantity() : 0;
            if (item.getProductId() == null || qty <= 0) {
                skippedItems++;
                continue;
            }
            CartResult result = cartService.addItem(
                    session,
                    item.getProductId(),
                    item.getVariantId(),
                    item.getSize(),
                    qty);
            switch (result) {
                case ADDED, UPDATED -> addedItems++;
                case CAPPED_TO_STOCK -> {
                    addedItems++;
                    warnings.add(item.getProductName() + " đã được điều chỉnh theo tồn kho hiện tại.");
                }
                case OUT_OF_STOCK, REMOVED -> {
                    skippedItems++;
                    warnings.add(item.getProductName() + " hiện đã hết hàng hoặc ngừng kinh doanh.");
                }
            }
        }

        ShoppingCart synced = cartService.syncCartWithDatabase(session);
        String msg;
        if (addedItems == 0) {
            msg = "Không thể mua lại vì các sản phẩm trong đơn hàng hiện đã hết hàng.";
        } else if (skippedItems > 0) {
            msg = "Đã thêm " + addedItems + " sản phẩm vào giỏ, " + skippedItems + " sản phẩm không còn hàng.";
        } else {
            msg = "Đã thêm lại " + addedItems + " sản phẩm từ đơn #" + orderId + " vào giỏ hàng.";
        }

        ReorderResultDto dto = new ReorderResultDto(
                addedItems,
                skippedItems,
                synced.getTotalItems(),
                msg,
                warnings);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, dto));
    }

    @GetMapping("/track")
    public ResponseEntity<ApiResponse<OrderTrackDto>> trackOrder(
            @RequestParam(name = "orderId") Integer orderId,
            @RequestParam(name = "contact") String contact) {
        String cleanContact = contact != null ? contact.trim() : "";
        if (orderId == null || orderId <= 0 || cleanContact.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ mã đơn hàng và số điện thoại hoặc email đặt hàng.");
        }

        Order order = orderRepository.findHeaderByOrderId(orderId)
                .orElseThrow(() -> new ApiResourceNotFoundException(
                        "Không tìm thấy đơn hàng khớp với mã đơn và thông tin liên hệ đã nhập."));

        if (!matchesOrderContact(order, cleanContact)) {
            throw new ApiResourceNotFoundException(
                    "Không tìm thấy đơn hàng khớp với mã đơn và thông tin liên hệ đã nhập.");
        }

        List<OrderViewItem> items = orderViewItemRepository.findByOrderIdOrderByDetailIdAsc(orderId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(OrderTrackDto.from(order, items)));
    }

    private boolean matchesOrderContact(Order order, String rawContact) {
        String normalized = rawContact.trim();
        String phone = order.getReceiverPhone() != null ? order.getReceiverPhone().trim() : "";
        if (!phone.isEmpty()) {
            String cleanInputDigits = normalized.replaceAll("[\\s.-]", "");
            if (phone.equalsIgnoreCase(cleanInputDigits)) {
                return true;
            }
        }
        String accountPhone = (order.getUser() != null && order.getUser().getPhone() != null)
                ? order.getUser().getPhone().trim()
                : "";
        if (!accountPhone.isEmpty()) {
            String cleanInputDigits = normalized.replaceAll("[\\s.-]", "");
            if (accountPhone.equalsIgnoreCase(cleanInputDigits)) {
                return true;
            }
        }
        String accountEmail = (order.getUser() != null && order.getUser().getEmail() != null)
                ? order.getUser().getEmail().trim().toLowerCase(Locale.ROOT)
                : "";
        return !accountEmail.isEmpty() && accountEmail.equals(normalized.toLowerCase(Locale.ROOT));
    }
}
