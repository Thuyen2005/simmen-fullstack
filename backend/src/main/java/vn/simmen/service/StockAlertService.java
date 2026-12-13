package vn.simmen.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.api.v1.admin.dto.AdminStockAlertDto;
import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.api.v1.dto.StockAlertRequest;
import vn.simmen.api.v1.dto.StockAlertResponse;
import vn.simmen.entity.Notification;
import vn.simmen.entity.Product;
import vn.simmen.entity.StockAlert;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.StockAlertRepository;

@Service
public class StockAlertService {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_NOTIFIED = "NOTIFIED";

    private final StockAlertRepository stockAlertRepository;
    private final ProductRepository productRepository;
    private final EmailService emailService;
    private final NotificationService notificationService;

    public StockAlertService(StockAlertRepository stockAlertRepository,
                             ProductRepository productRepository,
                             EmailService emailService,
                             NotificationService notificationService) {
        this.stockAlertRepository = stockAlertRepository;
        this.productRepository = productRepository;
        this.emailService = emailService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public long countPendingAlerts() {
        return stockAlertRepository.countByStatus(STATUS_PENDING);
    }

    @Transactional(rollbackFor = Exception.class)
    public StockAlertResponse subscribe(Integer productId,
                                        StockAlertRequest request,
                                        Integer userId) {
        if (productId == null || productId <= 0 || !productRepository.existsById(productId)) {
            throw new ApiResourceNotFoundException("Không tìm thấy sản phẩm yêu cầu.");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        String normalizedSize = normalizeOptional(request.size());
        String normalizedColor = normalizeOptional(request.colorName());

        List<StockAlert> existing = stockAlertRepository
                .findByProductIdAndEmailAndStatusOrderByAlertIdDesc(productId, normalizedEmail, STATUS_PENDING);
        for (StockAlert item : existing) {
            if (Objects.equals(normalizeOptional(item.getSize()), normalizedSize)
                    && Objects.equals(normalizeOptional(item.getColorName()), normalizedColor)) {
                return StockAlertResponse.from(item, true);
            }
        }

        StockAlert alert = new StockAlert();
        alert.setProductId(productId);
        alert.setVariantId(request.variantId());
        alert.setSize(normalizedSize);
        alert.setColorName(normalizedColor);
        alert.setEmail(normalizedEmail);
        alert.setUserId(userId);
        alert.setStatus(STATUS_PENDING);
        alert.setCreatedAt(LocalDateTime.now());

        StockAlert saved = stockAlertRepository.save(alert);
        return StockAlertResponse.from(saved, false);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminStockAlertDto> listForAdmin(String statusFilter, int page, int size) {
        int safePage = Math.max(0, page - 1);
        int safeSize = Math.max(1, Math.min(size, 50));
        PageRequest pageable = PageRequest.of(safePage, safeSize);

        Page<StockAlert> alertPage = "ALL".equalsIgnoreCase(statusFilter)
                ? stockAlertRepository.findAllByOrderByCreatedAtDescAlertIdDesc(pageable)
                : stockAlertRepository.findByStatusOrderByCreatedAtDescAlertIdDesc(
                        STATUS_NOTIFIED.equalsIgnoreCase(statusFilter) ? STATUS_NOTIFIED : STATUS_PENDING,
                        pageable);

        Set<Integer> productIds = alertPage.getContent().stream()
                .map(StockAlert::getProductId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Integer, Product> productMap = new HashMap<>();
        if (!productIds.isEmpty()) {
            for (Product p : productRepository.findAllById(productIds)) {
                productMap.put(p.getProductId(), p);
            }
        }

        return PageResponse.from(alertPage, alert -> AdminStockAlertDto.from(alert, productMap.get(alert.getProductId())));
    }

    @Transactional(rollbackFor = Exception.class)
    public int notifyPendingAlertsForProduct(Integer productId) {
        if (productId == null || productId <= 0) {
            throw new ApiResourceNotFoundException("Không tìm thấy sản phẩm.");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy sản phẩm."));

        List<StockAlert> pending = stockAlertRepository
                .findByProductIdAndStatusOrderByAlertIdDesc(productId, STATUS_PENDING);
        if (pending.isEmpty()) {
            return 0;
        }

        LocalDateTime now = LocalDateTime.now();
        for (StockAlert alert : pending) {
            alert.setStatus(STATUS_NOTIFIED);
            alert.setNotifiedAt(now);
        }
        stockAlertRepository.saveAll(pending);

        String productName = product.getProductName();
        Set<Integer> notifiedUserIds = new LinkedHashSet<>();
        for (StockAlert alert : pending) {
            emailService.sendStockAlertNotification(
                    alert.getEmail(),
                    productId,
                    productName,
                    alert.getSize(),
                    alert.getColorName());
            if (alert.getUserId() != null) {
                notifiedUserIds.add(alert.getUserId());
            }
        }
        if (!notifiedUserIds.isEmpty()) {
            String safeName = productName != null && !productName.isBlank()
                    ? productName.trim()
                    : "Sản phẩm #" + productId;
            String title = clampText("Sản phẩm bạn quan tâm đã có lại hàng", 120);
            String message = clampText(
                    "Thiết kế " + safeName + " đã bổ sung tồn kho. Đặt mua ngay trước khi hết size.",
                    300);
            String linkUrl = "/products/" + productId;
            for (Integer userId : notifiedUserIds) {
                notificationService.createNotification(
                        userId,
                        title,
                        message,
                        Notification.TYPE_PROMO,
                        linkUrl);
            }
        }
        return pending.size();
    }

    private String clampText(String raw, int maxLen) {
        if (raw == null || raw.length() <= maxLen) {
            return raw;
        }
        return raw.substring(0, Math.max(0, maxLen - 1)) + "…";
    }

    private String normalizeOptional(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
