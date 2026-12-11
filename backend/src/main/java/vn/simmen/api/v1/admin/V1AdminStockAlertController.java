package vn.simmen.api.v1.admin;

import java.util.Locale;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.simmen.api.v1.admin.dto.AdminStockAlertDto;
import vn.simmen.api.v1.admin.dto.AdminStockAlertNotifyResponse;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.service.StockAlertService;
import vn.simmen.util.PaginationUtils;

@RestController
@RequestMapping("/api/v1/admin/stock-alerts")
public class V1AdminStockAlertController {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final StockAlertService stockAlertService;

    public V1AdminStockAlertController(StockAlertService stockAlertService) {
        this.stockAlertService = stockAlertService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AdminStockAlertDto>>> listStockAlerts(
            @RequestParam(name = "status", required = false, defaultValue = "PENDING") String statusParam,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        String normalizedStatus = normalizeStatusFilter(statusParam);
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_PAGE_SIZE)) : DEFAULT_PAGE_SIZE;

        PageResponse<AdminStockAlertDto> response = stockAlertService.listForAdmin(normalizedStatus, page, size);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(response));
    }

    @PostMapping("/products/{productId}/notify")
    public ResponseEntity<ApiResponse<AdminStockAlertNotifyResponse>> notifyProductRestock(
            @PathVariable("productId") Integer productId) {
        int notified = stockAlertService.notifyPendingAlertsForProduct(productId);
        String msg = notified > 0
                ? "Đã đánh dấu hoàn tất & gửi thông báo có hàng cho " + notified + " yêu cầu."
                : "Không còn yêu cầu chờ thông báo nào cho sản phẩm này.";
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, new AdminStockAlertNotifyResponse(productId, notified)));
    }

    private String normalizeStatusFilter(String raw) {
        if (raw == null) {
            return "PENDING";
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        if ("ALL".equals(upper) || "NOTIFIED".equals(upper) || "PENDING".equals(upper)) {
            return upper;
        }
        return "PENDING";
    }
}
