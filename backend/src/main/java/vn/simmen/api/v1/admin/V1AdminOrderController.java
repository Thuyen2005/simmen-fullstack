package vn.simmen.api.v1.admin;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import vn.simmen.api.v1.admin.dto.AdminConfirmPaymentRequest;
import vn.simmen.api.v1.admin.dto.AdminOrderDetailDto;
import vn.simmen.api.v1.admin.dto.AdminOrderStatusRequest;
import vn.simmen.api.v1.admin.dto.AdminOrderStatusResponse;
import vn.simmen.api.v1.admin.dto.AdminOrderSummaryDto;
import vn.simmen.api.v1.common.ApiConflictException;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.entity.Order;
import vn.simmen.entity.PaymentTransaction;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.AdminOrderPage;
import vn.simmen.service.OrderService.OrderDetailData;
import vn.simmen.service.PaymentGatewayService;
import vn.simmen.util.PaginationUtils;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class V1AdminOrderController {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_CSV_EXPORT_ROWS = 5000;
    private static final DateTimeFormatter CSV_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final OrderService orderService;
    private final PaymentGatewayService paymentGatewayService;

    public V1AdminOrderController(OrderService orderService,
                                  PaymentGatewayService paymentGatewayService) {
        this.orderService = orderService;
        this.paymentGatewayService = paymentGatewayService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AdminOrderSummaryDto>>> listOrders(
            @RequestParam(name = "status", required = false) String statusParam,
            @RequestParam(name = "q", required = false) String qParam,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        Integer statusFilter = parseStatusFilter(statusParam);
        String cleanKeyword = PaginationUtils.clampKeyword(qParam, 100);
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_PAGE_SIZE)) : DEFAULT_PAGE_SIZE;

        AdminOrderPage result = orderService.searchOrdersForAdmin(statusFilter, cleanKeyword, page, size);
        PageResponse<AdminOrderSummaryDto> mapped = PageResponse.from(
                result.page(),
                o -> AdminOrderSummaryDto.from(
                        o,
                        result.quantitiesByOrderId().getOrDefault(o.getOrderId(), 0)));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(mapped));
    }

    @GetMapping("/export.csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(name = "status", required = false) String statusParam,
            @RequestParam(name = "q", required = false) String qParam) {
        Integer statusFilter = parseStatusFilter(statusParam);
        String cleanKeyword = PaginationUtils.clampKeyword(qParam, 100);
        List<Order> orders = orderService.getOrdersForCsvExport(statusFilter, cleanKeyword, MAX_CSV_EXPORT_ROWS);
        StringBuilder sb = new StringBuilder();
        sb.append("OrderId,OrderDate,ReceiverName,ReceiverPhone,ShippingAddress,VoucherCode,DiscountAmount,ShippingFee,TotalAmount,PaymentMethod,Status\r\n");
        for (Order o : orders) {
            sb.append(o.getOrderId()).append(',')
              .append(csvCell(o.getOrderDate() != null ? o.getOrderDate().format(CSV_DATE_FMT) : "")).append(',')
              .append(csvCell(o.getReceiverName())).append(',')
              .append(csvCell(o.getReceiverPhone())).append(',')
              .append(csvCell(o.getShippingAddress())).append(',')
              .append(csvCell(o.getVoucherCode())).append(',')
              .append(o.getDiscountAmount() != null ? o.getDiscountAmount() : 0L).append(',')
              .append(o.getShippingFee() != null ? o.getShippingFee() : 0L).append(',')
              .append(o.getTotalAmount() != null ? o.getTotalAmount() : 0L).append(',')
              .append(csvCell(o.getPaymentMethod())).append(',')
              .append(csvCell(o.getStatusLabel())).append("\r\n");
        }

        byte[] contentBytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] bomAndContent = new byte[3 + contentBytes.length];
        bomAndContent[0] = (byte) 0xEF;
        bomAndContent[1] = (byte) 0xBB;
        bomAndContent[2] = (byte) 0xBF;
        System.arraycopy(contentBytes, 0, bomAndContent, 3, contentBytes.length);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"simmen-orders.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bomAndContent);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminOrderDetailDto>> getOrderDetail(@PathVariable("id") Integer id) {
        OrderDetailData detailData = orderService.getAdminOrderDetail(id);
        PaymentTransaction tx = paymentGatewayService.findByOrderId(id).orElse(null);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(AdminOrderDetailDto.from(detailData.order(), detailData.items(), tx)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<AdminOrderStatusResponse>> updateStatus(
            @PathVariable("id") Integer id,
            @Valid @RequestBody AdminOrderStatusRequest request) {
        boolean unpaidWarning = orderService.updateOrderStatusByAdmin(id, request.status());
        OrderDetailData detailData = orderService.getAdminOrderDetail(id);
        PaymentTransaction tx = paymentGatewayService.findByOrderId(id).orElse(null);
        AdminOrderDetailDto dto = AdminOrderDetailDto.from(detailData.order(), detailData.items(), tx);
        String msg = unpaidWarning
                ? "Đã cập nhật trạng thái đơn #" + id + " (Lưu ý: đơn thanh toán online chưa ghi nhận đã thanh toán)."
                : "Đã cập nhật trạng thái đơn hàng #" + id + ".";
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, new AdminOrderStatusResponse(dto, unpaidWarning)));
    }

    @PostMapping("/{id}/confirm-payment")
    public ResponseEntity<ApiResponse<AdminOrderDetailDto>> confirmPayment(
            @PathVariable("id") Integer id,
            @Valid @RequestBody(required = false) AdminConfirmPaymentRequest request,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        String adminUsername = principal != null ? principal.getUsername() : "admin";
        String referenceNo = request != null ? request.referenceNo() : null;
        String note = request != null ? request.note() : null;

        boolean confirmed = paymentGatewayService.confirmPaymentByAdmin(id, adminUsername, referenceNo, note);
        if (!confirmed) {
            throw new ApiConflictException(
                    "Đơn hàng #" + id
                            + " không ở trạng thái có thể xác nhận thanh toán thủ công (đã thanh toán, đã hủy hoặc là đơn COD).");
        }
        OrderDetailData detailData = orderService.getAdminOrderDetail(id);
        PaymentTransaction tx = paymentGatewayService.findByOrderId(id).orElse(null);
        AdminOrderDetailDto dto = AdminOrderDetailDto.from(detailData.order(), detailData.items(), tx);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã xác nhận thanh toán cho đơn hàng #" + id + ".", dto));
    }

    private Integer parseStatusFilter(String raw) {
        Integer parsed = PaginationUtils.parseNonNegativeInt(raw);
        return (parsed != null && parsed >= Order.STATUS_PENDING && parsed <= Order.STATUS_CANCELLED)
                ? parsed
                : null;
    }

    private static String csvCell(String raw) {
        if (raw == null) {
            return "\"\"";
        }
        String sanitized = raw.replace("\r", " ").replace("\n", " ");
        if (!sanitized.isEmpty()) {
            char first = sanitized.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t') {
                sanitized = "'" + sanitized;
            }
        }
        return "\"" + sanitized.replace("\"", "\"\"") + "\"";
    }
}
