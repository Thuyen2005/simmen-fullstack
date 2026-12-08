package vn.simmen.controller.admin;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.validation.Valid;
import vn.simmen.dto.VoucherForm;
import vn.simmen.entity.Voucher;
import vn.simmen.service.VoucherService;
import vn.simmen.util.PaginationUtils;

@Controller
@RequestMapping("/admin/vouchers")
public class AdminVoucherController {

    private static final int ADMIN_VOUCHER_PAGE_SIZE = 10;

    private final VoucherService voucherService;

    public AdminVoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping
    public String listVouchers(@RequestParam(name = "editId", required = false) String editId,
                               @RequestParam(name = "keyword", required = false) String keyword,
                               @RequestParam(name = "page", required = false) String page,
                               Model model) {
        Integer parsedEditId = PaginationUtils.parsePositiveInt(editId);
        VoucherForm form = (parsedEditId != null)
                ? voucherService.findById(parsedEditId).map(VoucherForm::fromEntity).orElseGet(VoucherForm::new)
                : new VoucherForm();
        populate(model, form, keyword, PaginationUtils.parsePage(page));
        return "admin/vouchers";
    }

    @PostMapping("/save")
    public String saveVoucher(@Valid @ModelAttribute("voucherForm") VoucherForm form,
                              BindingResult bindingResult,
                              Model model) {
        form.setActive(Boolean.TRUE.equals(form.getActive()));
        if (bindingResult.hasErrors()) {
            String message = bindingResult.getFieldErrors().isEmpty()
                    ? "Dữ liệu mã giảm giá không hợp lệ."
                    : bindingResult.getFieldErrors().get(0).getDefaultMessage();
            model.addAttribute("errorMessage", message);
            populate(model, form, null, 1);
            return "admin/vouchers";
        }
        try {
            voucherService.saveVoucher(form.toEntity());
            return "redirect:/admin/vouchers?msg=saved";
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            populate(model, form, null, 1);
            return "admin/vouchers";
        }
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(@PathVariable("id") Integer id) {
        try {
            voucherService.toggleActive(id);
            return "redirect:/admin/vouchers?msg=toggled";
        } catch (IllegalArgumentException e) {
            return "redirect:/admin/vouchers?error=not_found";
        }
    }

    private void populate(Model model, VoucherForm form, String keyword, int page) {
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);
        Page<Voucher> voucherPage = voucherService.searchVouchersForAdmin(cleanKeyword, page, ADMIN_VOUCHER_PAGE_SIZE);
        model.addAttribute("voucherForm", form);
        model.addAttribute("vouchers", voucherPage.getContent());
        model.addAttribute("voucherPage", voucherPage);
        model.addAttribute("keyword", cleanKeyword);
        model.addAttribute("currentPage", voucherPage.getNumber() + 1);
        model.addAttribute("totalPages", Math.max(1, voucherPage.getTotalPages()));
        model.addAttribute("activeNav", "vouchers");
        model.addAttribute("pageTitle", "Quản lý mã giảm giá - SIMMEN Admin");
    }
}
