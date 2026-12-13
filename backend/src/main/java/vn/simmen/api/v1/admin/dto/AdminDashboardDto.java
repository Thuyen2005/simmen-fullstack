package vn.simmen.api.v1.admin.dto;

import java.util.List;

import vn.simmen.service.StatsService.RevenuePoint;

public record AdminDashboardDto(
        String range,
        long totalCompletedRevenue,
        long periodRevenue,
        long periodCompletedOrders,
        long totalOrders,
        long pendingOrders,
        long shippingOrders,
        long completedOrders,
        long cancelledOrders,
        long totalProducts,
        long totalCustomers,
        long lowStockCount,
        long pendingStockAlertCount,
        long totalReviewsCount,
        long hiddenReviewsCount,
        List<RevenuePoint> revenueSeries,
        List<AdminTopProductDto> topProducts,
        List<AdminLowStockProductDto> lowStockProducts,
        List<AdminOrderSummaryDto> urgentOrders) {
}
