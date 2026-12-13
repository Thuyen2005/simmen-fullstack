package vn.simmen.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.config.CacheConfig;
import vn.simmen.dto.CheckoutRequest;
import vn.simmen.entity.Notification;
import vn.simmen.entity.Order;
import vn.simmen.entity.OrderDetail;
import vn.simmen.entity.OrderViewItem;
import vn.simmen.entity.Product;
import vn.simmen.entity.ProductVariant;
import vn.simmen.entity.User;
import vn.simmen.model.CartItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.repository.OrderDetailRepository;
import vn.simmen.repository.OrderRepository;
import vn.simmen.repository.OrderViewItemRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.ProductVariantRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.util.PaginationUtils;
import vn.simmen.service.InventoryService.StockRestoreItem;
import vn.simmen.service.VoucherService.VoucherValidationResult;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    public static final long FREE_SHIPPING_THRESHOLD = 500_000L;
    public static final long STANDARD_SHIPPING_FEE = 30_000L;

    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final OrderViewItemRepository orderViewItemRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;
    private final VoucherService voucherService;
    private final NotificationService notificationService;
    private final LoyaltyService loyaltyService;
    private final PaymentGatewayService paymentGatewayService;
    private final EmailService emailService;
    private final InventoryService inventoryService;

    public OrderService(OrderRepository orderRepository,
                        OrderDetailRepository orderDetailRepository,
                        OrderViewItemRepository orderViewItemRepository,
                        ProductRepository productRepository,
                        ProductVariantRepository variantRepository,
                        UserRepository userRepository,
                        VoucherService voucherService,
                        NotificationService notificationService,
                        LoyaltyService loyaltyService,
                        PaymentGatewayService paymentGatewayService,
                        EmailService emailService,
                        InventoryService inventoryService) {
        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.orderViewItemRepository = orderViewItemRepository;
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.userRepository = userRepository;
        this.voucherService = voucherService;
        this.notificationService = notificationService;
        this.loyaltyService = loyaltyService;
        this.paymentGatewayService = paymentGatewayService;
        this.emailService = emailService;
        this.inventoryService = inventoryService;
    }

    public record AdminOrderPage(Page<Order> page, Map<Integer, Integer> quantitiesByOrderId) {
    }

    public record ShippingSummary(long shippingFee, long freeshipThreshold, long remainingForFreeship, int freeshipPercent) {
    }

    public long calculateShippingFee(long subtotal) {
        if (subtotal <= 0L) {
            return 0L;
        }
        return subtotal >= FREE_SHIPPING_THRESHOLD ? 0L : STANDARD_SHIPPING_FEE;
    }

    public ShippingSummary calculateShippingSummary(long subtotal) {
        long safeSubtotal = Math.max(0L, subtotal);
        long shippingFee = calculateShippingFee(safeSubtotal);
        long remaining = Math.max(0L, FREE_SHIPPING_THRESHOLD - safeSubtotal);
        int percent = safeSubtotal >= FREE_SHIPPING_THRESHOLD
                ? 100
                : (int) Math.min(100L, Math.round((safeSubtotal * 100.0) / FREE_SHIPPING_THRESHOLD));
        return new ShippingSummary(shippingFee, FREE_SHIPPING_THRESHOLD, remaining, percent);
    }

    public record OrderDetailData(Order order, List<OrderViewItem> items) {
    }

    private record LineSnapshot(Integer productId, Integer variantId, String size, int quantity, long unitPrice) {
    }

    public static class OrderBusinessException extends RuntimeException {
        public OrderBusinessException(String message) {
            super(message);
        }
    }

    public static class EmptyCartException extends OrderBusinessException {
        public EmptyCartException(String message) {
            super(message);
        }
    }

    public static class OutOfStockException extends OrderBusinessException {
        public OutOfStockException(String message) {
            super(message);
        }
    }

    public static class OrderNotFoundException extends OrderBusinessException {
        public OrderNotFoundException(String message) {
            super(message);
        }
    }

    public static class OrderCannotCancelException extends OrderBusinessException {
        public OrderCannotCancelException(String message) {
            super(message);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public Order placeOrder(Integer userId, ShoppingCart cart, CheckoutRequest request) {
        if (userId == null) {
            throw new OrderBusinessException("Vui lòng đăng nhập để đặt hàng.");
        }
        if (cart == null || cart.isEmpty()) {
            throw new EmptyCartException("Giỏ hàng của bạn đang trống.");
        }

        List<LineSnapshot> snapshots = new ArrayList<>();
        Set<Integer> affectedVariantProductIds = new LinkedHashSet<>();
        long totalAmount = 0L;

        Set<Integer> productIds = new LinkedHashSet<>();
        for (CartItem cartItem : cart.getItems()) {
            if (cartItem.getProductId() != null) {
                productIds.add(cartItem.getProductId());
            }
        }
        Map<Integer, Product> productsById = new HashMap<>();
        Map<Integer, List<ProductVariant>> variantsByProduct = new HashMap<>();
        if (!productIds.isEmpty()) {
            for (Product p : productRepository.findAllByProductIdInForUpdate(productIds)) {
                productsById.put(p.getProductId(), p);
            }
            for (ProductVariant v : variantRepository.findByProduct_ProductIdInOrderByVariantIdAsc(productIds)) {
                variantsByProduct.computeIfAbsent(v.getProduct().getProductId(), k -> new ArrayList<>()).add(v);
            }
        }

        for (CartItem cartItem : cart.getItems()) {
            Integer productId = cartItem.getProductId();
            int qty = cartItem.getQuantity();
            if (productId == null || qty <= 0) {
                throw new OutOfStockException("Dữ liệu sản phẩm trong giỏ hàng không hợp lệ.");
            }

            Product product = productsById.get(productId);
            if (product == null) {
                throw new OutOfStockException("Sản phẩm không còn tồn tại.");
            }

            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new OutOfStockException(
                        "Sản phẩm \"" + product.getProductName() + "\" hiện đã ngừng kinh doanh.");
            }

            final String requestedSize = cartItem.getSize() != null && !cartItem.getSize().isBlank()
                    ? cartItem.getSize().trim().toUpperCase()
                    : "M";
            String size = requestedSize;

            List<ProductVariant> productVariants = variantsByProduct.getOrDefault(productId, List.of());
            ProductVariant matchedVariant = null;
            if (cartItem.getVariantId() != null) {
                for (ProductVariant v : productVariants) {
                    if (Boolean.TRUE.equals(v.getActive()) && cartItem.getVariantId().equals(v.getVariantId())) {
                        matchedVariant = v;
                        break;
                    }
                }
                if (matchedVariant == null) {
                    throw new OutOfStockException(
                            "Phiên bản của sản phẩm \"" + product.getProductName() + "\" hiện không còn mở bán.");
                }
            } else if (!productVariants.isEmpty()) {
                ProductVariant fallbackMatch = null;
                for (ProductVariant v : productVariants) {
                    if (Boolean.TRUE.equals(v.getActive())
                            && v.getSize() != null
                            && v.getSize().equalsIgnoreCase(requestedSize)) {
                        int vStock = v.getStock() != null ? v.getStock() : 0;
                        if (vStock >= qty) {
                            matchedVariant = v;
                            break;
                        }
                        if (fallbackMatch == null || vStock > (fallbackMatch.getStock() != null ? fallbackMatch.getStock() : 0)) {
                            fallbackMatch = v;
                        }
                    }
                }
                if (matchedVariant == null) {
                    matchedVariant = fallbackMatch;
                }
                if (matchedVariant == null) {
                    throw new OutOfStockException(
                            "Sản phẩm \"" + product.getProductName() + "\" (Size " + requestedSize + ") hiện đã hết hàng.");
                }
            }

            long unitPrice;
            Integer variantIdSnapshot = null;
            if (matchedVariant != null) {
                if (!inventoryService.deductVariantStockWithoutSync(matchedVariant.getVariantId(), qty)) {
                    throw new OutOfStockException(
                            "Sản phẩm \"" + product.getProductName() + "\" (Size " + matchedVariant.getSize()
                                    + " - " + matchedVariant.getColorName() + ") không đủ tồn kho (chỉ còn "
                                    + matchedVariant.getStock() + " sản phẩm).");
                }
                affectedVariantProductIds.add(productId);
                variantIdSnapshot = matchedVariant.getVariantId();
                size = matchedVariant.getSize().toUpperCase();
                unitPrice = matchedVariant.getEffectivePrice(product);
            } else {
                if (!inventoryService.deductProductStock(productId, qty)) {
                    throw new OutOfStockException(
                            "Sản phẩm \"" + product.getProductName() + "\" không đủ tồn kho (chỉ còn "
                                    + product.getStock() + " sản phẩm).");
                }
                unitPrice = product.getPrice();
            }

            try {
                long lineSubTotal = Math.multiplyExact(unitPrice, (long) qty);
                totalAmount = Math.addExact(totalAmount, lineSubTotal);
            } catch (ArithmeticException ex) {
                throw new OrderBusinessException("Tổng giá trị đơn hàng vượt quá giới hạn cho phép.");
            }
            snapshots.add(new LineSnapshot(productId, variantIdSnapshot, size, qty, unitPrice));
        }
        inventoryService.syncProductsStockFromVariants(affectedVariantProductIds);

        long subtotal = totalAmount;
        long shippingFee = calculateShippingFee(subtotal);
        long discountAmount = 0L;
        String appliedVoucherCode = null;

        if (request.getVoucherCode() != null && !request.getVoucherCode().isBlank()) {
            VoucherValidationResult voucherResult = voucherService.validateAndCalculate(request.getVoucherCode(), subtotal);
            if (!voucherResult.valid()) {
                throw new OrderBusinessException(voucherResult.message());
            }
            if (!voucherService.consumeVoucherAtomically(voucherResult.voucher())) {
                throw new OrderBusinessException("Mã giảm giá vừa hết lượt sử dụng.");
            }
            discountAmount = voucherResult.discountAmount();
            appliedVoucherCode = voucherResult.code();
        }

        long finalTotal;
        try {
            finalTotal = Math.max(0L, Math.addExact(Math.max(0L, subtotal - discountAmount), shippingFee));
        } catch (ArithmeticException ex) {
            throw new OrderBusinessException("Tổng giá trị đơn hàng vượt quá giới hạn cho phép.");
        }

        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new OrderBusinessException("Không tìm thấy tài khoản người dùng."));

        String method = request.getPaymentMethod() != null ? request.getPaymentMethod().trim().toUpperCase(Locale.ROOT) : "COD";
        if (!"VIETQR".equals(method) && !"VNPAY".equals(method)) {
            method = "COD";
        }
        boolean isOnline = !"COD".equals(method);

        Order order = new Order();
        order.setUser(owner);
        order.setOrderDate(LocalDateTime.now());
        order.setReceiverName(request.getReceiverName().trim());
        order.setReceiverPhone(request.getReceiverPhone().trim());
        order.setShippingAddress(request.getShippingAddress().trim());
        order.setNote(request.getNote() != null && !request.getNote().isBlank() ? request.getNote().trim() : null);
        order.setShippingFee(shippingFee);
        order.setDiscountAmount(discountAmount);
        order.setVoucherCode(appliedVoucherCode);
        order.setTotalAmount(finalTotal);
        order.setPaymentMethod(method);
        order.setPaymentStatus(isOnline ? Order.PAYMENT_PENDING : Order.PAYMENT_UNPAID);
        order.setStatus(Order.STATUS_PENDING);

        for (LineSnapshot snap : snapshots) {
            OrderDetail detail = new OrderDetail();
            detail.setProduct(productRepository.getReferenceById(snap.productId()));
            if (snap.variantId() != null) {
                detail.setVariant(variantRepository.getReferenceById(snap.variantId()));
            }
            detail.setSize(snap.size());
            detail.setQuantity(snap.quantity());
            detail.setUnitPrice(snap.unitPrice());
            order.addDetail(detail);
        }

        Order savedOrder = orderRepository.saveAndFlush(order);
        if (!"COD".equals(method)) {
            paymentGatewayService.createTransactionForOrder(savedOrder, method);
        }
        notificationService.createNotification(
                userId,
                "Đặt hàng thành công #" + savedOrder.getOrderId(),
                "Đơn hàng #" + savedOrder.getOrderId() + " trị giá "
                        + String.format("%,d", finalTotal).replace(',', '.')
                        + "đ đã được ghi nhận và đang chờ xác nhận.",
                Notification.TYPE_ORDER,
                "/orders/" + savedOrder.getOrderId());
        emailService.sendOrderConfirmation(savedOrder);
        log.info("Placed orderId={} userId={} subtotal={} shippingFee={} discount={} total={} voucher={}",
                savedOrder.getOrderId(), userId, subtotal, shippingFee, discountAmount, finalTotal, appliedVoucherCode);
        return savedOrder;
    }

    @Transactional(readOnly = true)
    public Page<Order> getOrdersByUserAndStatus(Integer userId, Integer status, int page, int size) {
        if (userId == null) {
            return Page.empty();
        }
        int safeSize = Math.max(1, Math.min(size, 50));
        boolean filterStatus = status != null && status >= Order.STATUS_PENDING && status <= Order.STATUS_CANCELLED;
        return PaginationUtils.fetchClampedPage(
                page, safeSize, null,
                pageable -> filterStatus
                        ? orderRepository.findByUser_UserIdAndStatusOrderByOrderDateDescOrderIdDesc(userId, status, pageable)
                        : orderRepository.findByUser_UserIdOrderByOrderDateDescOrderIdDesc(userId, pageable));
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getCustomerOrderStatusCounts(Integer userId) {
        Map<String, Long> counts = new HashMap<>();
        counts.put("pending", 0L);
        counts.put("shipping", 0L);
        counts.put("completed", 0L);
        counts.put("cancelled", 0L);
        if (userId == null) {
            return counts;
        }
        for (Object[] row : orderRepository.countOrdersByUserGroupedByStatus(userId)) {
            if (row == null || row.length < 2 || row[0] == null || row[1] == null) {
                continue;
            }
            int status = ((Number) row[0]).intValue();
            long cnt = ((Number) row[1]).longValue();
            switch (status) {
                case Order.STATUS_PENDING -> counts.put("pending", cnt);
                case Order.STATUS_SHIPPING -> counts.put("shipping", cnt);
                case Order.STATUS_COMPLETED -> counts.put("completed", cnt);
                case Order.STATUS_CANCELLED -> counts.put("cancelled", cnt);
                default -> {
                    // Other status ignored for summary counts
                }
            }
        }
        return counts;
    }

    @Transactional(readOnly = true)
    public OrderDetailData getCustomerOrderDetail(Integer orderId, Integer userId) {
        if (orderId == null || userId == null) {
            throw new OrderNotFoundException("Không tìm thấy đơn hàng.");
        }
        Order order = orderRepository.findHeaderByOrderIdAndUser_UserId(orderId, userId)
                .orElseThrow(() -> new OrderNotFoundException("Không tìm thấy đơn hàng."));
        List<OrderViewItem> items = orderViewItemRepository.findByOrderIdAndUserIdOrderByDetailIdAsc(orderId, userId);
        return new OrderDetailData(order, items);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public void cancelOrderByCustomer(Integer orderId, Integer userId) {
        if (orderId == null || userId == null) {
            throw new OrderNotFoundException("Không tìm thấy đơn hàng.");
        }
        Order order = orderRepository.findByOrderIdAndUser_UserId(orderId, userId)
                .orElseThrow(() -> new OrderNotFoundException("Không tìm thấy đơn hàng."));

        if (Order.PAYMENT_PAID.equalsIgnoreCase(order.getPaymentStatus())) {
            throw new OrderCannotCancelException("Đơn hàng đã thanh toán trực tuyến, không thể tự hủy. Vui lòng liên hệ hỗ trợ.");
        }
        if (!order.isCancellable()) {
            throw new OrderCannotCancelException("Chỉ có thể hủy đơn hàng đang ở trạng thái Chờ xác nhận.");
        }

        List<StockRestoreItem> restoreItems = inventoryService.snapshotRestoreItems(order);

        int updated = orderRepository.cancelPendingOrderByOwner(orderId, userId);
        if (updated == 0) {
            throw new OrderCannotCancelException("Đơn hàng đã thay đổi trạng thái, không thể hủy.");
        }

        paymentGatewayService.cancelPendingTransactionForOrder(orderId, "CANCELLED_BY_CUSTOMER");
        inventoryService.restoreStockAndVoucher(restoreItems, order.getVoucherCode());
        notificationService.createNotification(
                userId,
                "Đã hủy đơn hàng #" + orderId,
                "Đơn hàng #" + orderId + " đã được hủy theo yêu cầu của bạn.",
                Notification.TYPE_ORDER,
                "/orders/" + orderId);
        log.info("Customer cancelled orderId={} userId={} voucherReleased={}",
                orderId, userId, order.getVoucherCode());
    }

    @Transactional(readOnly = true)
    public AdminOrderPage searchOrdersForAdmin(Integer statusFilter, String keyword, int page, int pageSize) {
        Integer normalizedStatus = (statusFilter != null && statusFilter >= Order.STATUS_PENDING
                && statusFilter <= Order.STATUS_CANCELLED) ? statusFilter : null;
        String pattern = PaginationUtils.escapeLikePattern(keyword);
        Sort sort = Sort.by(Sort.Order.desc("orderDate"), Sort.Order.desc("orderId"));
        Page<Order> result = PaginationUtils.fetchClampedPage(
                page, pageSize, sort,
                pageable -> orderRepository.searchAdminOrders(normalizedStatus, pattern, pageable));

        Map<Integer, Integer> quantities = getOrderQuantities(result.getContent());
        return new AdminOrderPage(result, quantities);
    }

    @Transactional(readOnly = true)
    public Map<Integer, Integer> getOrderQuantities(List<Order> orders) {
        Map<Integer, Integer> quantities = new HashMap<>();
        if (orders == null || orders.isEmpty()) {
            return quantities;
        }
        List<Integer> orderIds = orders.stream().map(Order::getOrderId).toList();
        if (!orderIds.isEmpty()) {
            for (Object[] row : orderDetailRepository.sumQuantitiesByOrderIds(orderIds)) {
                Integer id = (Integer) row[0];
                Number qty = (Number) row[1];
                quantities.put(id, qty != null ? qty.intValue() : 0);
            }
        }
        return quantities;
    }

    @Transactional(readOnly = true)
    public List<Order> getOrdersForCsvExport(Integer statusFilter, int maxRows) {
        return getOrdersForCsvExport(statusFilter, null, maxRows);
    }

    @Transactional(readOnly = true)
    public List<Order> getOrdersForCsvExport(Integer statusFilter, String keyword, int maxRows) {
        int safeLimit = Math.max(1, Math.min(maxRows, 10_000));
        Integer normalizedStatus = (statusFilter != null && statusFilter >= Order.STATUS_PENDING
                && statusFilter <= Order.STATUS_CANCELLED) ? statusFilter : null;
        String pattern = PaginationUtils.escapeLikePattern(keyword);
        Sort sort = Sort.by(Sort.Order.desc("orderDate"), Sort.Order.desc("orderId"));
        return orderRepository.searchAdminOrders(
                normalizedStatus,
                pattern,
                org.springframework.data.domain.PageRequest.of(0, safeLimit, sort)).getContent();
    }

    @Transactional(readOnly = true)
    public OrderDetailData getAdminOrderDetail(Integer orderId) {
        if (orderId == null) {
            throw new OrderNotFoundException("Không tìm thấy đơn hàng.");
        }
        Order order = orderRepository.findHeaderByOrderId(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Không tìm thấy đơn hàng."));
        List<OrderViewItem> items = orderViewItemRepository.findByOrderIdOrderByDetailIdAsc(orderId);
        return new OrderDetailData(order, items);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)
    public boolean updateOrderStatusByAdmin(Integer orderId, int newStatus) {
        if (orderId == null) {
            throw new OrderNotFoundException("Không tìm thấy đơn hàng.");
        }
        Order order = orderRepository.findWithDetailsByOrderId(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Không tìm thấy đơn hàng."));

        int current = order.getStatus() != null ? order.getStatus() : -1;
        boolean validTransition = (current == Order.STATUS_PENDING
                && (newStatus == Order.STATUS_SHIPPING || newStatus == Order.STATUS_CANCELLED))
                || (current == Order.STATUS_SHIPPING
                && (newStatus == Order.STATUS_COMPLETED || newStatus == Order.STATUS_CANCELLED));

        if (!validTransition) {
            throw new OrderCannotCancelException(
                    "Không thể chuyển trạng thái từ \"" + order.getStatusLabel() + "\" sang trạng thái được chọn.");
        }

        boolean unpaidOnlineWarning = newStatus != Order.STATUS_CANCELLED
                && !"COD".equalsIgnoreCase(order.getPaymentMethod())
                && !Order.PAYMENT_PAID.equalsIgnoreCase(order.getPaymentStatus());
        if (unpaidOnlineWarning) {
            log.warn("Admin advancing unpaid online orderId={} method={} paymentStatus={} -> status={}",
                    orderId, order.getPaymentMethod(), order.getPaymentStatus(), newStatus);
        }

        List<StockRestoreItem> restoreItems = newStatus == Order.STATUS_CANCELLED
                ? inventoryService.snapshotRestoreItems(order)
                : List.of();
        String voucherCode = order.getVoucherCode();

        int updated = newStatus == Order.STATUS_CANCELLED
                ? orderRepository.cancelOrderByAdminIfMatches(orderId, current)
                : orderRepository.updateStatusIfMatches(orderId, current, newStatus);
        if (updated == 0) {
            throw new OrderCannotCancelException("Đơn hàng vừa được cập nhật bởi phiên khác, vui lòng tải lại.");
        }

        if (newStatus == Order.STATUS_CANCELLED) {
            paymentGatewayService.cancelPendingTransactionForOrder(orderId, "CANCELLED_BY_ADMIN");
            inventoryService.restoreStockAndVoucher(restoreItems, voucherCode);
        } else if (newStatus == Order.STATUS_COMPLETED) {
            loyaltyService.awardPointsForCompletedOrder(order);
        }

        if (order.getUser() != null) {
            String statusText = switch (newStatus) {
                case Order.STATUS_SHIPPING -> "Đơn hàng #" + orderId + " đang được giao đến bạn.";
                case Order.STATUS_COMPLETED -> "Đơn hàng #" + orderId + " đã giao thành công. Cảm ơn bạn đã tin dùng SIMMEN!";
                case Order.STATUS_CANCELLED -> "Đơn hàng #" + orderId + " đã bị hủy bởi quản trị viên.";
                default -> "Đơn hàng #" + orderId + " vừa được cập nhật trạng thái.";
            };
            notificationService.createNotification(
                    order.getUser().getUserId(),
                    "Cập nhật đơn hàng #" + orderId,
                    statusText,
                    Notification.TYPE_ORDER,
                    "/orders/" + orderId);
            order.setStatus(newStatus);
            emailService.sendOrderStatusUpdated(order);
        }
        log.info("Admin updated orderId={} status {} -> {}", orderId, current, newStatus);
        return unpaidOnlineWarning;
    }
}
