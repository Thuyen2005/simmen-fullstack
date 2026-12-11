package vn.simmen.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.dto.StockAlertRequest;
import vn.simmen.api.v1.dto.StockAlertResponse;
import vn.simmen.entity.StockAlert;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.StockAlertRepository;

@Service
public class StockAlertService {

    private static final String STATUS_PENDING = "PENDING";

    private final StockAlertRepository stockAlertRepository;
    private final ProductRepository productRepository;

    public StockAlertService(StockAlertRepository stockAlertRepository,
                             ProductRepository productRepository) {
        this.stockAlertRepository = stockAlertRepository;
        this.productRepository = productRepository;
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

    private String normalizeOptional(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
