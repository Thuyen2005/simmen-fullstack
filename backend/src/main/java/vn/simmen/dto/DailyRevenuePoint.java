package vn.simmen.dto;

import java.time.LocalDate;

public record DailyRevenuePoint(LocalDate revenueDate, long completedOrders, long dailyRevenue) {
}
