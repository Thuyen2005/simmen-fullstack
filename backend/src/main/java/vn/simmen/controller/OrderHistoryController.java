package vn.simmen.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import vn.simmen.entity.Order;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.OrderCannotCancelException;
import vn.simmen.service.OrderService.OrderDetailData;
import vn.simmen.service.OrderService.OrderNotFoundException;
import vn.simmen.util.PaginationUtils;

@Controller
@RequestMapping("/orders")
public class OrderHistoryController {

    private static final int ORDER_PAGE_SIZE = 10;

    private final OrderService orderService;

    public OrderHistoryController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public String listOrders(@AuthenticationPrincipal SimmenUserDetails principal,
                             @RequestParam(name = "status", required = false) String status,
                             @RequestParam(name = "page", required = false) String page,
                             Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        Integer statusFilter = PaginationUtils.parseNonNegativeInt(status);
        Integer normalizedStatus = (statusFilter != null
                && statusFilter >= Order.STATUS_PENDING
                && statusFilter <= Order.STATUS_CANCELLED) ? statusFilter : null;
        Page<Order> orderPage = orderService.getOrdersByUserAndStatus(
                principal.getUserId(), normalizedStatus, PaginationUtils.parsePage(page), ORDER_PAGE_SIZE);
        List<Order> orders = orderPage.getContent();
        model.addAttribute("orderPage", orderPage);
        model.addAttribute("orders", orders);
        model.addAttribute("orderQuantities", orderService.getOrderQuantities(orders));
        model.addAttribute("orderCounts", orderService.getCustomerOrderStatusCounts(principal.getUserId()));
        model.addAttribute("selectedStatus", normalizedStatus);
        model.addAttribute("currentPage", orderPage.getNumber() + 1);
        model.addAttribute("totalPages", Math.max(1, orderPage.getTotalPages()));
        model.addAttribute("pageTitle", "Đơn hàng của tôi - SIMMEN");
        return "orders";
    }

    @GetMapping("/{id}")
    public String viewOrderDetail(@PathVariable("id") Integer orderId,
                                  @AuthenticationPrincipal SimmenUserDetails principal,
                                  Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            OrderDetailData detailData = orderService.getCustomerOrderDetail(orderId, principal.getUserId());
            model.addAttribute("order", detailData.order());
            model.addAttribute("orderItems", detailData.items());
            model.addAttribute("pageTitle", "Chi tiết đơn hàng #" + orderId + " - SIMMEN");
            return "order-detail";
        } catch (OrderNotFoundException e) {
            return "redirect:/orders?error=not_found";
        }
    }

    @PostMapping("/{id}/cancel")
    public String cancelOrder(@PathVariable("id") Integer orderId,
                              @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            orderService.cancelOrderByCustomer(orderId, principal.getUserId());
            return "redirect:/orders?msg=cancelled";
        } catch (OrderNotFoundException e) {
            return "redirect:/orders?error=not_found";
        } catch (OrderCannotCancelException e) {
            return "redirect:/orders/" + orderId + "?error=cannot_cancel";
        }
    }
}
