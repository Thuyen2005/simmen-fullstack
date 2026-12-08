package vn.simmen.controller.admin;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import vn.simmen.entity.Order;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.AdminOrderPage;
import vn.simmen.service.OrderService.OrderCannotCancelException;
import vn.simmen.service.OrderService.OrderDetailData;
import vn.simmen.service.OrderService.OrderNotFoundException;
import vn.simmen.util.PaginationUtils;

@Controller
@RequestMapping("/admin/orders")
public class AdminOrderController {

    private static final int ADMIN_ORDER_PAGE_SIZE = 10;
    private static final int MAX_CSV_EXPORT_ROWS = 5000;
    private static final DateTimeFormatter CSV_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public String listOrders(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "page", required = false) String page,
            Model model) {
        Integer parsedStatus = PaginationUtils.parseNonNegativeInt(status);
        Integer statusFilter = (parsedStatus != null
                && parsedStatus >= Order.STATUS_PENDING
                && parsedStatus <= Order.STATUS_CANCELLED) ? parsedStatus : null;
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);
        int parsedPage = PaginationUtils.parsePage(page);
        AdminOrderPage result = orderService.searchOrdersForAdmin(statusFilter, cleanKeyword, parsedPage, ADMIN_ORDER_PAGE_SIZE);
        model.addAttribute("orders", result.page().getContent());
        model.addAttribute("orderPage", result.page());
        model.addAttribute("orderQuantities", result.quantitiesByOrderId());
        model.addAttribute("selectedStatus", statusFilter);
        model.addAttribute("keyword", cleanKeyword);
        model.addAttribute("currentPage", result.page().getNumber() + 1);
        model.addAttribute("totalPages", Math.max(1, result.page().getTotalPages()));
        model.addAttribute("activeNav", "orders");
        model.addAttribute("pageTitle", "Quản lý đơn hàng - SIMMEN Admin");
        return "admin/orders";
    }

    @GetMapping("/export-csv")
    public ResponseEntity<byte[]> exportCsv(@RequestParam(name = "status", required = false) String status) {
        Integer parsedStatus = PaginationUtils.parseNonNegativeInt(status);
        Integer statusFilter = (parsedStatus != null
                && parsedStatus >= Order.STATUS_PENDING
                && parsedStatus <= Order.STATUS_CANCELLED) ? parsedStatus : null;
        List<Order> orders = orderService.getOrdersForCsvExport(statusFilter, MAX_CSV_EXPORT_ROWS);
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
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"simmen-orders.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bomAndContent);
    }

    private String csvCell(String raw) {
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

    @GetMapping("/{id}")
    public String viewOrderDetail(@PathVariable("id") Integer id, Model model) {
        try {
            OrderDetailData detailData = orderService.getAdminOrderDetail(id);
            model.addAttribute("order", detailData.order());
            model.addAttribute("orderItems", detailData.items());
            model.addAttribute("activeNav", "orders");
            model.addAttribute("pageTitle", "Đơn hàng #" + id + " - SIMMEN Admin");
            return "admin/order-detail";
        } catch (OrderNotFoundException e) {
            return "redirect:/admin/orders?error=not_found";
        }
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable("id") Integer id,
                               @RequestParam("status") String newStatus) {
        Integer parsedStatus = PaginationUtils.parseNonNegativeInt(newStatus);
        if (parsedStatus == null) {
            return "redirect:/admin/orders/" + id + "?error=invalid_transition";
        }
        try {
            boolean unpaidWarning = orderService.updateOrderStatusByAdmin(id, parsedStatus);
            return "redirect:/admin/orders/" + id + "?msg=status_updated"
                    + (unpaidWarning ? "&warn=unpaid_online" : "");
        } catch (OrderNotFoundException e) {
            return "redirect:/admin/orders?error=not_found";
        } catch (OrderCannotCancelException e) {
            return "redirect:/admin/orders/" + id + "?error=invalid_transition";
        }
    }
}
