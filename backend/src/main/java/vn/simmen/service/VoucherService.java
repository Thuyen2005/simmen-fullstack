package vn.simmen.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.entity.Voucher;
import vn.simmen.repository.VoucherRepository;
import vn.simmen.util.PaginationUtils;

@Service
public class VoucherService {

    private static final Logger log = LoggerFactory.getLogger(VoucherService.class);

    private final VoucherRepository voucherRepository;

    public VoucherService(VoucherRepository voucherRepository) {
        this.voucherRepository = voucherRepository;
    }

    public record VoucherValidationResult(
            boolean valid,
            String code,
            long discountAmount,
            String message,
            Voucher voucher) {
    }

    @Transactional(readOnly = true)
    public VoucherValidationResult validateAndCalculate(String rawCode, long subtotal) {
        if (rawCode == null || rawCode.isBlank()) {
            return new VoucherValidationResult(false, null, 0L, "Vui lòng nhập mã giảm giá.", null);
        }
        String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
        Optional<Voucher> opt = voucherRepository.findByCodeIgnoreCase(normalized);
        if (opt.isEmpty()) {
            return new VoucherValidationResult(false, normalized, 0L, "Mã giảm giá không tồn tại.", null);
        }

        Voucher v = opt.get();
        if (!Boolean.TRUE.equals(v.getActive())) {
            return new VoucherValidationResult(false, v.getCode(), 0L, "Mã giảm giá hiện đã tạm khóa.", null);
        }
        if (v.getExpiresAt() != null && v.getExpiresAt().isBefore(LocalDateTime.now())) {
            return new VoucherValidationResult(false, v.getCode(), 0L, "Mã giảm giá đã hết hạn sử dụng.", null);
        }
        int used = v.getUsedCount() != null ? v.getUsedCount() : 0;
        int limit = v.getUsageLimit() != null ? v.getUsageLimit() : 0;
        if (used >= limit) {
            return new VoucherValidationResult(false, v.getCode(), 0L, "Mã giảm giá đã hết lượt sử dụng.", null);
        }
        if (subtotal < 0L) {
            return new VoucherValidationResult(false, v.getCode(), 0L, "Tổng tiền đơn hàng không hợp lệ.", null);
        }
        long minOrder = v.getMinOrderAmount() != null ? v.getMinOrderAmount() : 0L;
        if (subtotal < minOrder) {
            return new VoucherValidationResult(false, v.getCode(), 0L,
                    "Đơn hàng cần tối thiểu " + String.format("%,d", minOrder).replace(',', '.') + "đ để dùng mã này.",
                    null);
        }

        long discount;
        if ("PERCENT".equalsIgnoreCase(v.getDiscountType())) {
            discount = BigDecimal.valueOf(subtotal)
                    .multiply(BigDecimal.valueOf(v.getDiscountValue()))
                    .divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
                    .min(BigDecimal.valueOf(subtotal))
                    .longValue();
            if (v.getMaxDiscount() != null && v.getMaxDiscount() > 0) {
                discount = Math.min(discount, v.getMaxDiscount());
            }
        } else {
            discount = v.getDiscountValue();
        }
        discount = Math.max(0L, Math.min(discount, subtotal));

        return new VoucherValidationResult(true, v.getCode(), discount,
                "Áp dụng mã " + v.getCode() + " thành công!", v);
    }

    @Transactional
    @CacheEvict(value = "publicVouchers", allEntries = true)
    public boolean consumeVoucherAtomically(Voucher voucher) {
        if (voucher == null || voucher.getVoucherId() == null) {
            return false;
        }
        return voucherRepository.incrementUsageIfAvailable(voucher.getVoucherId(), LocalDateTime.now()) > 0;
    }

    @Transactional
    @CacheEvict(value = "publicVouchers", allEntries = true)
    public boolean releaseVoucherIfUsed(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        boolean released = voucherRepository.decrementUsageByCode(normalized) > 0;
        if (released) {
            log.info("Released 1 voucher usage quota for code={}", normalized);
        }
        return released;
    }

    @Transactional(readOnly = true)
    public Page<Voucher> searchVouchersForAdmin(String keyword, int page, int pageSize) {
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);
        String pattern = PaginationUtils.escapeLikePattern(cleanKeyword);
        Sort sort = Sort.by(Sort.Order.desc("voucherId"));
        return PaginationUtils.fetchClampedPage(
                page, pageSize, sort,
                pageable -> voucherRepository.searchAdminVouchers(pattern, pageable));
    }

    @Transactional(readOnly = true)
    @Cacheable("publicVouchers")
    public List<Voucher> getPublicVouchers() {
        LocalDateTime now = LocalDateTime.now();
        return voucherRepository.findActivePublicVouchers("SMPT-%")
                .stream()
                .filter(v -> v.getExpiresAt() == null || v.getExpiresAt().isAfter(now))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<Voucher> findById(Integer id) {
        return id != null ? voucherRepository.findById(id) : Optional.empty();
    }

    @Transactional
    @CacheEvict(value = "publicVouchers", allEntries = true)
    public Voucher saveVoucher(Voucher input) {
        String code = input.getCode() != null ? input.getCode().trim().toUpperCase(Locale.ROOT) : "";
        if (code.isEmpty()) {
            throw new IllegalArgumentException("Mã giảm giá không được để trống.");
        }
        if (code.length() > 30) {
            throw new IllegalArgumentException("Mã giảm giá tối đa 30 ký tự.");
        }
        Integer idToCheck = input.getVoucherId() != null ? input.getVoucherId() : -1;
        if (voucherRepository.existsByCodeIgnoreCaseAndVoucherIdNot(code, idToCheck)) {
            throw new IllegalArgumentException("Mã giảm giá '" + code + "' đã tồn tại.");
        }

        Voucher entity = (input.getVoucherId() != null)
                ? voucherRepository.findById(input.getVoucherId())
                        .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy mã giảm giá."))
                : new Voucher();

        String normalizedType = "PERCENT".equalsIgnoreCase(input.getDiscountType()) ? "PERCENT" : "FIXED";
        long rawDiscountValue = input.getDiscountValue() != null ? input.getDiscountValue() : 0L;
        if (rawDiscountValue <= 0L) {
            throw new IllegalArgumentException("Giá trị giảm giá phải lớn hơn 0.");
        }
        if ("PERCENT".equals(normalizedType) && rawDiscountValue > 100L) {
            throw new IllegalArgumentException("Giảm giá theo phần trăm không được vượt quá 100%.");
        }

        int nextUsageLimit = input.getUsageLimit() != null && input.getUsageLimit() > 0 ? input.getUsageLimit() : 100;
        int currentUsedCount = entity.getUsedCount() != null ? entity.getUsedCount() : 0;
        if (nextUsageLimit < currentUsedCount) {
            throw new IllegalArgumentException(
                    "Giới hạn lượt dùng (" + nextUsageLimit + ") không được nhỏ hơn số lượt đã sử dụng (" + currentUsedCount + ").");
        }

        entity.setCode(code);
        entity.setDiscountType(normalizedType);
        entity.setDiscountValue(rawDiscountValue);
        entity.setMaxDiscount(input.getMaxDiscount() != null && input.getMaxDiscount() > 0 ? input.getMaxDiscount() : null);
        entity.setMinOrderAmount(input.getMinOrderAmount() != null && input.getMinOrderAmount() >= 0 ? input.getMinOrderAmount() : 0L);
        entity.setUsageLimit(nextUsageLimit);
        entity.setExpiresAt(input.getExpiresAt());
        entity.setActive(Boolean.TRUE.equals(input.getActive()));
        if (entity.getUsedCount() == null) {
            entity.setUsedCount(0);
        }
        Voucher saved = voucherRepository.save(entity);
        log.info("Admin saved voucher code={} id={} active={}", saved.getCode(), saved.getVoucherId(), saved.getActive());
        return saved;
    }

    @Transactional
    @CacheEvict(value = "publicVouchers", allEntries = true)
    public boolean toggleActive(Integer id) {
        Voucher v = voucherRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy mã giảm giá."));
        boolean next = !Boolean.TRUE.equals(v.getActive());
        v.setActive(next);
        voucherRepository.save(v);
        log.info("Admin toggled voucher code={} id={} active={}", v.getCode(), v.getVoucherId(), next);
        return next;
    }
}
