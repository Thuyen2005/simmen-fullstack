package vn.simmen.dto;

import java.util.List;

import vn.simmen.entity.Product;

public record DashboardStats(
        long totalCompletedRevenue,
        long totalOrders,
        long pendingOrders,
        long shippingOrders,
        long completedOrders,
        long cancelledOrders,
        long totalProducts,
        long totalCustomers,
        long lowStockCount,
        List<DailyRevenuePoint> dailyRevenues,
        List<TopProductStat> topProducts,
        List<Product> lowStockProducts) {
}
