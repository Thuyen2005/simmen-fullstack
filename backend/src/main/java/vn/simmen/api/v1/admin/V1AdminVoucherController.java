package vn.simmen.api.v1.admin;

import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import vn.simmen.api.v1.admin.dto.AdminVoucherDto;
import vn.simmen.api.v1.admin.dto.AdminVoucherRequest;
import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.entity.Voucher;
import vn.simmen.service.VoucherService;
import vn.simmen.util.PaginationUtils;

@RestController
@RequestMapping("/api/v1/admin/vouchers")
public class V1AdminVoucherController {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final VoucherService voucherService;

    public V1AdminVoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AdminVoucherDto>>> listVouchers(
            @RequestParam(name = "q", required = false) String qParam,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        String cleanKeyword = PaginationUtils.clampKeyword(qParam, 100);
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_PAGE_SIZE)) : DEFAULT_PAGE_SIZE;

        Page<Voucher> voucherPage = voucherService.searchVouchersForAdmin(cleanKeyword, page, size);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(PageResponse.from(voucherPage, AdminVoucherDto::from)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AdminVoucherDto>> createVoucher(@Valid @RequestBody AdminVoucherRequest request) {
        Voucher saved = voucherService.saveVoucher(toEntity(null, request));
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã tạo mã giảm giá " + saved.getCode() + ".", AdminVoucherDto.from(saved)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminVoucherDto>> updateVoucher(
            @PathVariable("id") Integer id,
            @Valid @RequestBody AdminVoucherRequest request) {
        voucherService.findById(id)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy mã giảm giá #" + id + "."));
        Voucher saved = voucherService.saveVoucher(toEntity(id, request));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã cập nhật mã giảm giá " + saved.getCode() + ".", AdminVoucherDto.from(saved)));
    }

    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<ApiResponse<AdminVoucherDto>> toggleActive(@PathVariable("id") Integer id) {
        Voucher existing = voucherService.findById(id)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy mã giảm giá #" + id + "."));
        boolean nextActive = voucherService.toggleActive(id);
        existing.setActive(nextActive);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(
                        nextActive ? "Đã kích hoạt mã giảm giá." : "Đã tạm ngưng mã giảm giá.",
                        AdminVoucherDto.from(existing)));
    }

    private static Voucher toEntity(Integer id, AdminVoucherRequest request) {
        Voucher v = new Voucher();
        v.setVoucherId(id);
        v.setCode(request.code());
        v.setDiscountType(request.discountType());
        v.setDiscountValue(request.discountValue());
        v.setMaxDiscount(request.maxDiscount());
        v.setMinOrderAmount(request.minOrderAmount() != null ? request.minOrderAmount() : 0L);
        v.setUsageLimit(request.usageLimit());
        v.setExpiresAt(request.expiresAt());
        v.setActive(request.active() == null || Boolean.TRUE.equals(request.active()));
        return v;
    }
}
