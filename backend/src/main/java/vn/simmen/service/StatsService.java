package vn.simmen.service;

import java.sql.Date;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.dto.DailyRevenuePoint;
import vn.simmen.dto.DashboardStats;
import vn.simmen.dto.TopProductStat;
import vn.simmen.entity.Order;
import vn.simmen.entity.Product;
import vn.simmen.repository.OrderRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class StatsService {

    public static final int LOW_STOCK_THRESHOLD = 10;
    private static final DateTimeFormatter LABEL_DAY_FMT = DateTimeFormatter.ofPattern("dd/MM");

    public record RevenuePoint(String label, long completedOrders, long revenue) {
    }

    private final JdbcTemplate jdbcTemplate;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public StatsService(JdbcTemplate jdbcTemplate,
                        OrderRepository orderRepository,
                        ProductRepository productRepository,
                        UserRepository userRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    public DashboardStats getDashboardStats() {
        List<DailyRevenuePoint> dailyRevenues = jdbcTemplate.query(
                """
                SELECT revenueDate, completedOrders, dailyRevenue
                FROM dbo.View_DailyRevenue
                WHERE revenueDate >= DATEADD(DAY, -90, CAST(GETDATE() AS DATE))
                ORDER BY revenueDate ASC
                """,
                (rs, rowNum) -> {
                    Date d = rs.getDate("revenueDate");
                    return new DailyRevenuePoint(
                            d != null ? d.toLocalDate() : null,
                            rs.getLong("completedOrders"),
                            rs.getLong("dailyRevenue"));
                });

        List<TopProductStat> topProducts = jdbcTemplate.query(
                """
                SELECT TOP 5 p.productId, p.productName, p.image,
                       SUM(od.quantity) AS totalSold,
                       SUM(CAST(od.quantity AS BIGINT) * od.unitPrice) AS totalRevenue
                FROM dbo.OrderDetails od
                INNER JOIN dbo.Orders o ON od.orderId = o.orderId
                INNER JOIN dbo.Products p ON od.productId = p.productId
                WHERE o.status = 2
                GROUP BY p.productId, p.productName, p.image
                ORDER BY totalSold DESC, totalRevenue DESC
                """,
                (rs, rowNum) -> new TopProductStat(
                        rs.getInt("productId"),
                        rs.getString("productName"),
                        rs.getString("image"),
                        rs.getLong("totalSold"),
                        rs.getLong("totalRevenue")));

        Long rawTotalRevenue = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(dailyRevenue), 0) FROM dbo.View_DailyRevenue",
                Long.class);
        long totalCompletedRevenue = rawTotalRevenue != null ? rawTotalRevenue : 0L;
        long pendingOrders = 0L;
        long shippingOrders = 0L;
        long completedOrders = 0L;
        long cancelledOrders = 0L;
        long totalOrders = 0L;
        for (Object[] row : orderRepository.countOrdersGroupedByStatus()) {
            if (row == null || row.length < 2 || row[0] == null || row[1] == null) {
                continue;
            }
            int status = ((Number) row[0]).intValue();
            long cnt = ((Number) row[1]).longValue();
            totalOrders += cnt;
            switch (status) {
                case Order.STATUS_PENDING -> pendingOrders = cnt;
                case Order.STATUS_SHIPPING -> shippingOrders = cnt;
                case Order.STATUS_COMPLETED -> completedOrders = cnt;
                case Order.STATUS_CANCELLED -> cancelledOrders = cnt;
                default -> {
                    // Other status counted in totalOrders only
                }
            }
        }
        long totalProducts = productRepository.count();
        long totalCustomers = userRepository.countByRole(0);
        List<Product> lowStockProducts = productRepository
                .findTop20ByActiveTrueAndStockLessThanEqualOrderByStockAscProductIdAsc(LOW_STOCK_THRESHOLD);
        long lowStockCount = productRepository.countByActiveTrueAndStockLessThanEqual(LOW_STOCK_THRESHOLD);

        return new DashboardStats(
                totalCompletedRevenue,
                totalOrders,
                pendingOrders,
                shippingOrders,
                completedOrders,
                cancelledOrders,
                totalProducts,
                totalCustomers,
                lowStockCount,
                dailyRevenues,
                topProducts,
                lowStockProducts);
    }

    public List<RevenuePoint> getRevenueSeriesByRange(String range) {
        String normalized = normalizeRange(range);
        if ("12m".equals(normalized)) {
            return jdbcTemplate.query(
                    """
                    SELECT YEAR(revenueDate) AS yr,
                           MONTH(revenueDate) AS mo,
                           COALESCE(SUM(completedOrders), 0) AS ordersCount,
                           COALESCE(SUM(dailyRevenue), 0) AS totalRev
                    FROM dbo.View_DailyRevenue
                    WHERE revenueDate >= DATEADD(MONTH, -12, CAST(GETDATE() AS DATE))
                    GROUP BY YEAR(revenueDate), MONTH(revenueDate)
                    ORDER BY yr ASC, mo ASC
                    """,
                    (rs, rowNum) -> new RevenuePoint(
                            String.format(Locale.ROOT, "%02d/%04d", rs.getInt("mo"), rs.getInt("yr")),
                            rs.getLong("ordersCount"),
                            rs.getLong("totalRev")));
        }

        int daysBack = "7d".equals(normalized) ? -7 : -30;
        return jdbcTemplate.query(
                """
                SELECT revenueDate, completedOrders, dailyRevenue
                FROM dbo.View_DailyRevenue
                WHERE revenueDate >= DATEADD(DAY, ?, CAST(GETDATE() AS DATE))
                ORDER BY revenueDate ASC
                """,
                (rs, rowNum) -> {
                    Date d = rs.getDate("revenueDate");
                    String label = d != null ? d.toLocalDate().format(LABEL_DAY_FMT) : "";
                    return new RevenuePoint(
                            label,
                            rs.getLong("completedOrders"),
                            rs.getLong("dailyRevenue"));
                },
                daysBack);
    }

    public static String normalizeRange(String range) {
        if (range == null) {
            return "30d";
        }
        return switch (range.trim().toLowerCase(Locale.ROOT)) {
            case "7d" -> "7d";
            case "12m" -> "12m";
            default -> "30d";
        };
    }
}
