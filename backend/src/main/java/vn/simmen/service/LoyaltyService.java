package vn.simmen.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.entity.LoyaltyTransaction;
import vn.simmen.entity.Notification;
import vn.simmen.entity.Order;
import vn.simmen.entity.User;
import vn.simmen.entity.Voucher;
import vn.simmen.repository.LoyaltyTransactionRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.repository.VoucherRepository;

@Service
public class LoyaltyService {

    private static final Logger log = LoggerFactory.getLogger(LoyaltyService.class);

    public static final int POINTS_TO_REDEEM_VOUCHER = 500;
    public static final long REDEEM_VOUCHER_AMOUNT = 50_000L;
    public static final long REDEEM_VOUCHER_MIN_ORDER = 200_000L;
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final LoyaltyTransactionRepository txRepository;
    private final UserRepository userRepository;
    private final VoucherRepository voucherRepository;
    private final NotificationService notificationService;

    public LoyaltyService(LoyaltyTransactionRepository txRepository,
                          UserRepository userRepository,
                          VoucherRepository voucherRepository,
                          NotificationService notificationService) {
        this.txRepository = txRepository;
        this.userRepository = userRepository;
        this.voucherRepository = voucherRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<LoyaltyTransaction> getHistory(Integer userId) {
        if (userId == null) {
            return List.of();
        }
        return txRepository.findTop20ByUser_UserIdOrderByCreatedAtDescTxIdDesc(userId);
    }

    @Transactional
    public int awardPointsForCompletedOrder(Order order) {
        if (order == null || order.getOrderId() == null || order.getUser() == null) {
            return 0;
        }
        Integer orderId = order.getOrderId();
        Integer userId = order.getUser().getUserId();
        if (txRepository.existsByOrderIdAndPointsDeltaGreaterThan(orderId, 0)) {
            return 0;
        }
        long total = order.getTotalAmount() != null ? order.getTotalAmount() : 0L;
        int points = (int) Math.max(1L, total / 1000L);

        userRepository.addLoyaltyPoints(userId, points);

        LoyaltyTransaction tx = new LoyaltyTransaction();
        tx.setUser(userRepository.getReferenceById(userId));
        tx.setOrderId(orderId);
        tx.setPointsDelta(points);
        tx.setReason("Tích điểm đơn hàng hoàn thành #" + orderId);
        tx.setCreatedAt(LocalDateTime.now());
        txRepository.save(tx);

        notificationService.createNotification(
                userId,
                "Bạn nhận được +" + points + " SIMMEN Points",
                "Đơn hàng #" + orderId + " đã hoàn thành. Tích đủ 500 điểm để đổi Voucher 50.000đ tại Hồ sơ.",
                Notification.TYPE_LOYALTY,
                "/profile");

        log.info("Awarded {} loyalty points to userId={} for orderId={}", points, userId, orderId);
        return points;
    }

    @Transactional(rollbackFor = Exception.class)
    public Voucher redeemPointsForVoucher(Integer userId) {
        if (userId == null) {
            throw new IllegalArgumentException("Vui lòng đăng nhập để đổi điểm.");
        }
        int deducted = userRepository.deductLoyaltyPointsIfEnough(userId, POINTS_TO_REDEEM_VOUCHER);
        if (deducted == 0) {
            throw new IllegalArgumentException(
                    "Bạn cần tối thiểu " + POINTS_TO_REDEEM_VOUCHER + " SIMMEN Points để đổi Voucher 50.000đ.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));

        String code = generateUniqueVoucherCode();
        Voucher voucher = new Voucher();
        voucher.setCode(code);
        voucher.setDiscountType("FIXED");
        voucher.setDiscountValue(REDEEM_VOUCHER_AMOUNT);
        voucher.setMaxDiscount(null);
        voucher.setMinOrderAmount(REDEEM_VOUCHER_MIN_ORDER);
        voucher.setUsageLimit(1);
        voucher.setUsedCount(0);
        voucher.setExpiresAt(LocalDateTime.now().plusDays(30));
        voucher.setActive(Boolean.TRUE);
        Voucher savedVoucher = voucherRepository.save(voucher);

        LoyaltyTransaction tx = new LoyaltyTransaction();
        tx.setUser(user);
        tx.setOrderId(null);
        tx.setPointsDelta(-POINTS_TO_REDEEM_VOUCHER);
        tx.setReason("Đổi mã giảm giá 50.000đ (" + code + ")");
        tx.setCreatedAt(LocalDateTime.now());
        txRepository.save(tx);

        notificationService.createNotification(
                userId,
                "Đổi Voucher thành công: " + code,
                "Mã giảm giá 50.000đ (đơn từ 200.000đ, hạn 30 ngày) đã sẵn sàng áp dụng ở trang Thanh toán.",
                Notification.TYPE_LOYALTY,
                "/checkout?voucher=" + code);

        return savedVoucher;
    }

    private String generateUniqueVoucherCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("SMPT-");
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            String candidate = sb.toString();
            if (voucherRepository.findByCodeIgnoreCase(candidate).isEmpty()) {
                return candidate;
            }
        }
        return "SMPT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
    }
}
