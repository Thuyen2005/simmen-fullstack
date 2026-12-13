package vn.simmen.api.v1.admin;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.simmen.api.v1.admin.dto.AdminDashboardDto;
import vn.simmen.api.v1.admin.dto.AdminLowStockProductDto;
import vn.simmen.api.v1.admin.dto.AdminOrderSummaryDto;
import vn.simmen.api.v1.admin.dto.AdminTopProductDto;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.dto.DashboardStats;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.AdminOrderPage;
import vn.simmen.service.ReviewService;
import vn.simmen.service.StatsService;
import vn.simmen.service.StatsService.RevenuePoint;
import vn.simmen.service.StockAlertService;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
public class V1AdminDashboardController {

    private final StatsService statsService;
    private final OrderService orderService;
    private final ReviewService reviewService;
    private final StockAlertService stockAlertService;

    public V1AdminDashboardController(StatsService statsService,
                                      OrderService orderService,
                                      ReviewService reviewService,
                                      StockAlertService stockAlertService) {
        this.statsService = statsService;
        this.orderService = orderService;
        this.reviewService = reviewService;
        this.stockAlertService = stockAlertService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<AdminDashboardDto>> getDashboard(
            @RequestParam(name = "range", required = false, defaultValue = "30d") String range) {
        String normalizedRange = StatsService.normalizeRange(range);
        DashboardStats stats = statsService.getDashboardStats();
        List<RevenuePoint> series = statsService.getRevenueSeriesByRange(normalizedRange);

        long periodRevenue = 0L;
        long periodCompletedOrders = 0L;
        for (RevenuePoint pt : series) {
            periodRevenue += pt.revenue();
            periodCompletedOrders += pt.completedOrders();
        }

        List<AdminTopProductDto> topProducts = stats.topProducts().stream()
                .map(AdminTopProductDto::from)
                .toList();
        List<AdminLowStockProductDto> lowStockProducts = stats.lowStockProducts().stream()
                .map(AdminLowStockProductDto::from)
                .toList();

        AdminOrderPage urgentPage = orderService.searchOrdersForAdmin(null, null, 1, 8);
        List<AdminOrderSummaryDto> urgentOrders = urgentPage.page().getContent().stream()
                .map(o -> AdminOrderSummaryDto.from(
                        o,
                        urgentPage.quantitiesByOrderId().getOrDefault(o.getOrderId(), 0)))
                .toList();

        AdminDashboardDto dto = new AdminDashboardDto(
                normalizedRange,
                stats.totalCompletedRevenue(),
                periodRevenue,
                periodCompletedOrders,
                stats.totalOrders(),
                stats.pendingOrders(),
                stats.shippingOrders(),
                stats.completedOrders(),
                stats.cancelledOrders(),
                stats.totalProducts(),
                stats.totalCustomers(),
                stats.lowStockCount(),
                stockAlertService.countPendingAlerts(),
                reviewService.countAllReviews(),
                reviewService.countHiddenReviews(),
                series,
                topProducts,
                lowStockProducts,
                urgentOrders);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(dto));
    }
}
