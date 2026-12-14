package vn.simmen.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.transaction.support.TransactionTemplate;

import vn.simmen.api.v1.dto.VietqrWebhookPayload;
import vn.simmen.entity.Notification;
import vn.simmen.entity.Order;
import vn.simmen.entity.PaymentTransaction;
import vn.simmen.repository.OrderRepository;
import vn.simmen.repository.PaymentTransactionRepository;
import vn.simmen.service.OrderService.OrderNotFoundException;

@Service
public class PaymentGatewayService {

    private static final Logger log = LoggerFactory.getLogger(PaymentGatewayService.class);
    private static final DateTimeFormatter VNPAY_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Pattern TXN_REF_PATTERN = Pattern.compile(
            "(?i)(?:^|[^A-Z0-9]|SIMMEN)SM(\\d+)[_\\-\\s]?([A-Z0-9]{10})(?=$|[^A-Z0-9])");
    static final String DEFAULT_DEV_VNPAY_TMN_CODE = "SIMMEN_SANDBOX";
    static final String DEFAULT_DEV_VNPAY_HASH_SECRET = "SIMMEN_DEV_SANDBOX_SECRET_KEY_2026";
    public static final int PAYMENT_TTL_MINUTES = 15;

    private final PaymentTransactionRepository paymentTxRepository;
    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;
    private final NotificationService notificationService;
    private final TransactionTemplate requiresNewTxTemplate;
    private final EmailService emailService;

    @Value("${simmen.payment.vietqr.bank-id:MB}")
    private String vietqrBankId = "MB";

    @Value("${simmen.payment.vietqr.account-no:0349901691}")
    private String vietqrAccountNo = "0349901691";

    @Value("${simmen.payment.vietqr.account-name:HOANG THUYEN}")
    private String vietqrAccountName = "HOANG THUYEN";

    @Value("${simmen.payment.vietqr.webhook-secret:}")
    private String vietqrWebhookSecret = "";

    @Value("${simmen.payment.vietqr.webhook-check-account:true}")
    private boolean vietqrWebhookCheckAccount = true;

    @Value("${simmen.payment.vnpay.enabled:true}")
    private boolean vnpayEnabled = true;

    @Value("${simmen.payment.vnpay.tmn-code:SIMMEN_SANDBOX}")
    private String vnpayTmnCode;

    @Value("${simmen.payment.vnpay.hash-secret:SIMMEN_DEV_SANDBOX_SECRET_KEY_2026}")
    private String vnpayHashSecret;

    @Value("${simmen.payment.vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}")
    private String vnpayPayUrl;

    @Value("${simmen.payment.sandbox-confirm-enabled:true}")
    private boolean sandboxConfirmEnabled;

    public PaymentGatewayService(PaymentTransactionRepository paymentTxRepository,
                                 OrderRepository orderRepository,
                                 InventoryService inventoryService,
                                 NotificationService notificationService,
                                 PlatformTransactionManager transactionManager) {
        this(paymentTxRepository, orderRepository, inventoryService, notificationService, transactionManager, null);
    }

    @Autowired
    public PaymentGatewayService(PaymentTransactionRepository paymentTxRepository,
                                 OrderRepository orderRepository,
                                 InventoryService inventoryService,
                                 NotificationService notificationService,
                                 PlatformTransactionManager transactionManager,
                                 EmailService emailService) {
        this.paymentTxRepository = paymentTxRepository;
        this.orderRepository = orderRepository;
        this.inventoryService = inventoryService;
        this.notificationService = notificationService;
        this.requiresNewTxTemplate = new TransactionTemplate(transactionManager);
        this.requiresNewTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.emailService = emailService;
    }

    @PostConstruct
    public void validatePaymentConfiguration() {
        if (sandboxConfirmEnabled) {
            return;
        }
        if (vietqrBankId == null || vietqrBankId.trim().isEmpty()) {
            throw new IllegalStateException(
                    "VietQR bank-id must be configured when simmen.payment.sandbox-confirm-enabled is false");
        }
        if (vietqrAccountNo == null || vietqrAccountNo.trim().isEmpty()) {
            throw new IllegalStateException(
                    "VietQR account-no must be configured when simmen.payment.sandbox-confirm-enabled is false");
        }
        if (!vnpayEnabled) {
            return;
        }
        String tmn = vnpayTmnCode == null ? "" : vnpayTmnCode.trim();
        String secret = vnpayHashSecret == null ? "" : vnpayHashSecret.trim();
        if (secret.isEmpty() || DEFAULT_DEV_VNPAY_HASH_SECRET.equals(secret)) {
            throw new IllegalStateException(
                    "VNPAY hash-secret must be configured with a non-default secret when simmen.payment.sandbox-confirm-enabled is false");
        }
        if (tmn.isEmpty() || DEFAULT_DEV_VNPAY_TMN_CODE.equals(tmn)) {
            throw new IllegalStateException(
                    "VNPAY tmn-code must be configured with a non-default code when simmen.payment.sandbox-confirm-enabled is false");
        }
    }

    public record IpnResult(String rspCode, String message, Integer orderId, boolean paid) {
        public IpnResult(String rspCode, String message, Integer orderId) {
            this(rspCode, message, orderId, false);
        }
    }

    public record WebhookResult(boolean success, String status, String message, Integer orderId, boolean paid) {
    }

    @Transactional
    public PaymentTransaction createTransactionForOrder(Order order, String provider) {
        String normalizedProvider = "VNPAY".equalsIgnoreCase(provider) ? "VNPAY" : "VIETQR";
        LocalDateTime now = LocalDateTime.now();

        PaymentTransaction tx = new PaymentTransaction();
        tx.setOrder(order);
        tx.setProvider(normalizedProvider);
        tx.setTxnRef("SM" + order.getOrderId() + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT));
        tx.setIdempotencyKey("IDEMP-" + order.getOrderId() + "-" + UUID.randomUUID());
        tx.setAmount(order.getTotalAmount());
        tx.setStatus(PaymentTransaction.STATUS_PENDING);
        tx.setExpiresAt(now.plusMinutes(PAYMENT_TTL_MINUTES));
        tx.setCreatedAt(now);
        return paymentTxRepository.save(tx);
    }

    @Transactional(readOnly = true)
    public Optional<PaymentTransaction> findByOrderId(Integer orderId) {
        return orderId != null ? paymentTxRepository.findByOrder_OrderId(orderId) : Optional.empty();
    }

    public String getVietqrBankId() {
        return vietqrBankId;
    }

    public String getVietqrAccountNo() {
        return vietqrAccountNo;
    }

    public String getVietqrAccountName() {
        return vietqrAccountName;
    }

    public boolean isSandboxConfirmEnabled() {
        return sandboxConfirmEnabled;
    }

    public boolean isVnpayEnabled() {
        return vnpayEnabled;
    }

    public boolean isVietqrWebhookConfigured() {
        return vietqrWebhookSecret != null && !vietqrWebhookSecret.trim().isEmpty();
    }

    public String buildVietQrImageUrl(Order order, PaymentTransaction tx) {
        String addInfo = "SIMMEN " + tx.getTxnRef();
        return "https://img.vietqr.io/image/"
                + urlEncode(vietqrBankId) + "-" + urlEncode(vietqrAccountNo) + "-compact2.png"
                + "?amount=" + order.getTotalAmount()
                + "&addInfo=" + urlEncode(addInfo)
                + "&accountName=" + urlEncode(vietqrAccountName);
    }

    public String buildVnpayPaymentUrl(Order order, PaymentTransaction tx, String returnUrl, String clientIp) {
        LocalDateTime now = LocalDateTime.now();
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", vnpayTmnCode);
        params.put("vnp_Amount", String.valueOf((order.getTotalAmount() != null ? order.getTotalAmount() : 0L) * 100L));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", tx.getTxnRef());
        params.put("vnp_OrderInfo", "Thanh toan don hang SIMMEN #" + order.getOrderId());
        params.put("vnp_OrderType", "fashion");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", returnUrl);
        params.put("vnp_IpAddr", (clientIp != null && !clientIp.isBlank()) ? clientIp : "127.0.0.1");
        params.put("vnp_CreateDate", VNPAY_FMT.format(now));
        params.put("vnp_ExpireDate", VNPAY_FMT.format(tx.getExpiresAt()));

        String hashData = buildQueryString(params, true);
        String secureHash = hmacSha512(vnpayHashSecret, hashData);
        return vnpayPayUrl + "?" + hashData + "&vnp_SecureHash=" + secureHash;
    }

    public boolean verifyVnpaySignature(Map<String, String> params) {
        if (params == null || !params.containsKey("vnp_SecureHash")) {
            return false;
        }
        String receivedHash = params.get("vnp_SecureHash");
        if (receivedHash == null || receivedHash.isBlank()) {
            return false;
        }
        Map<String, String> filtered = new TreeMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            if (key != null && !key.equals("vnp_SecureHash") && !key.equals("vnp_SecureHashType")
                    && entry.getValue() != null && !entry.getValue().isEmpty()) {
                filtered.put(key, entry.getValue());
            }
        }
        String expectedHash = hmacSha512(vnpayHashSecret, buildQueryString(filtered, true));
        return MessageDigest.isEqual(
                expectedHash.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8),
                receivedHash.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
    }

    @Transactional(rollbackFor = Exception.class)
    public IpnResult handleVnpayIpn(Map<String, String> params) {
        if (!verifyVnpaySignature(params)) {
            return new IpnResult("97", "Invalid Signature", null);
        }
        String txnRef = params.get("vnp_TxnRef");
        if (txnRef == null || txnRef.isBlank()) {
            return new IpnResult("01", "Order not found", null);
        }
        Optional<PaymentTransaction> opt = paymentTxRepository.findByTxnRef(txnRef.trim());
        if (opt.isEmpty()) {
            return new IpnResult("01", "Order not found", null);
        }
        PaymentTransaction tx = opt.get();
        long expectedVnpAmount = (tx.getAmount() != null ? tx.getAmount() : 0L) * 100L;
        long receivedAmount;
        try {
            receivedAmount = Long.parseLong(params.getOrDefault("vnp_Amount", "-1"));
        } catch (NumberFormatException e) {
            return new IpnResult("04", "Invalid Amount", tx.getOrder().getOrderId());
        }
        if (receivedAmount != expectedVnpAmount) {
            return new IpnResult("04", "Invalid Amount", tx.getOrder().getOrderId());
        }

        if (PaymentTransaction.STATUS_PAID.equals(tx.getStatus())) {
            return new IpnResult("02", "Order already confirmed", tx.getOrder().getOrderId(), true);
        }
        if (!PaymentTransaction.STATUS_PENDING.equals(tx.getStatus())) {
            return new IpnResult("02", "Order no longer pending", tx.getOrder().getOrderId(), false);
        }
        LocalDateTime now = LocalDateTime.now();
        if (tx.getExpiresAt() != null && !tx.getExpiresAt().isAfter(now)) {
            return new IpnResult("02", "Order payment expired", tx.getOrder().getOrderId(), false);
        }

        String responseCode = params.getOrDefault("vnp_ResponseCode", "");
        String transactionStatus = params.get("vnp_TransactionStatus");
        boolean txStatusOk = transactionStatus == null
                || transactionStatus.isBlank()
                || "00".equals(transactionStatus.trim());
        String gatewayNo = params.getOrDefault("vnp_TransactionNo", "VNPAY-SANDBOX");
        Integer orderId = tx.getOrder().getOrderId();

        if ("00".equals(responseCode) && txStatusOk) {
            if (!markOrderAndTransactionPaid(tx, gatewayNo, params.toString(), now)) {
                return new IpnResult("02", "Order already confirmed or expired", orderId, false);
            }
            if (tx.getOrder().getUser() != null) {
                notificationService.createNotification(
                        tx.getOrder().getUser().getUserId(),
                        "Thanh toán thành công #" + orderId,
                        "Đã nhận thanh toán trực tuyến cho đơn hàng #" + orderId + ". SIMMEN sẽ sớm giao hàng cho bạn.",
                        Notification.TYPE_ORDER,
                        "/orders/" + orderId);
            }
            if (emailService != null) {
                emailService.sendPaymentReceived(tx.getOrder(), gatewayNo);
            }
            log.info("Confirmed payment via IPN txnRef={} orderId={} gwNo={}", txnRef, orderId, gatewayNo);
            return new IpnResult("00", "Confirm Success", orderId, true);
        }

        return new IpnResult("00", "Payment Not Successful", orderId, false);
    }

    public boolean verifyVietqrWebhookAuth(String authorizationHeader, String fallbackSecretHeader) {
        if (!isVietqrWebhookConfigured()) {
            return false;
        }
        String expected = vietqrWebhookSecret.trim();
        String provided = extractWebhookToken(authorizationHeader, fallbackSecretHeader);
        if (provided == null || provided.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8));
    }

    private String extractWebhookToken(String authorizationHeader, String fallbackSecretHeader) {
        if (authorizationHeader != null && !authorizationHeader.isBlank()) {
            String trimmed = authorizationHeader.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (lower.startsWith("apikey ")) {
                return trimmed.substring(7).trim();
            }
            if (lower.startsWith("bearer ")) {
                return trimmed.substring(7).trim();
            }
            return trimmed;
        }
        if (fallbackSecretHeader != null && !fallbackSecretHeader.isBlank()) {
            return fallbackSecretHeader.trim();
        }
        return null;
    }

    public String extractNormalizedTxnRef(String content, String code) {
        String fromCode = matchTxnRef(code);
        if (fromCode != null) {
            return fromCode;
        }
        return matchTxnRef(content);
    }

    private String matchTxnRef(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Matcher matcher = TXN_REF_PATTERN.matcher(raw.trim());
        if (!matcher.find()) {
            return null;
        }
        return "SM" + matcher.group(1) + "_" + matcher.group(2).toUpperCase(Locale.ROOT);
    }

    @Transactional(rollbackFor = Exception.class)
    public WebhookResult handleVietqrWebhook(VietqrWebhookPayload payload) {
        if (payload == null) {
            return new WebhookResult(true, "IGNORED_INVALID", "Payload trống.", null, false);
        }
        if (payload.transferType() != null && !"in".equalsIgnoreCase(payload.transferType().trim())) {
            return new WebhookResult(true, "IGNORED_OUTGOING", "Bỏ qua giao dịch tiền ra.", null, false);
        }
        if (vietqrWebhookCheckAccount && !matchesConfiguredAccount(payload.accountNumber(), payload.subAccount())) {
            log.warn("VietQR webhook account mismatch: received accountNumber={} subAccount={}",
                    payload.accountNumber(), payload.subAccount());
            return new WebhookResult(true, "IGNORED_ACCOUNT_MISMATCH", "Không khớp tài khoản nhận tiền.", null, false);
        }

        String txnRef = extractNormalizedTxnRef(payload.content(), payload.code());
        if (txnRef == null) {
            log.info("VietQR webhook unmatched content: id={} code={} amount={}",
                    payload.id(), payload.code(), payload.transferAmount());
            return new WebhookResult(true, "UNMATCHED_CONTENT",
                    "Không tìm thấy mã giao dịch SIMMEN trong nội dung chuyển khoản.", null, false);
        }

        Optional<PaymentTransaction> opt = paymentTxRepository.findByTxnRef(txnRef);
        if (opt.isEmpty()) {
            return new WebhookResult(true, "ORDER_NOT_FOUND", "Không tìm thấy giao dịch tương ứng.", null, false);
        }
        PaymentTransaction tx = opt.get();
        Integer orderId = tx.getOrder() != null ? tx.getOrder().getOrderId() : null;

        if (PaymentTransaction.STATUS_PAID.equals(tx.getStatus())) {
            return new WebhookResult(true, "ALREADY_PAID", "Giao dịch đã được ghi nhận trước đó.", orderId, true);
        }
        if (!PaymentTransaction.STATUS_PENDING.equals(tx.getStatus())) {
            return new WebhookResult(true, "ORDER_NOT_PENDING",
                    "Giao dịch không còn ở trạng thái chờ thanh toán.", orderId, false);
        }

        long transferAmount = payload.transferAmount() != null ? payload.transferAmount() : 0L;
        long expectedAmount = tx.getAmount() != null ? tx.getAmount() : 0L;
        if (transferAmount < expectedAmount) {
            log.warn("VietQR webhook insufficient amount orderId={} txnRef={} received={} expected={}",
                    orderId, txnRef, transferAmount, expectedAmount);
            return new WebhookResult(true, "INSUFFICIENT_AMOUNT",
                    "Số tiền chuyển khoản nhỏ hơn giá trị đơn hàng; cần Admin đối soát thủ công.", orderId, false);
        }

        LocalDateTime now = LocalDateTime.now();
        if (tx.getExpiresAt() != null && !tx.getExpiresAt().isAfter(now)) {
            log.warn("VietQR webhook received after expiry orderId={} txnRef={}", orderId, txnRef);
            return new WebhookResult(true, "EXPIRED",
                    "Giao dịch đã quá thời hạn thanh toán; cần Admin đối soát thủ công.", orderId, false);
        }

        String gatewayNo = buildSePayGatewayNo(payload);
        if (payload.referenceCode() != null && !payload.referenceCode().isBlank()
                && orderId != null
                && paymentTxRepository.existsByGatewayTransNoAndOrder_OrderIdNot(gatewayNo, orderId)) {
            log.warn("VietQR webhook duplicate gateway reference orderId={} txnRef={} gwNo={}",
                    orderId, txnRef, gatewayNo);
            return new WebhookResult(true, "DUPLICATE_GATEWAY_REF",
                    "Mã tham chiếu ngân hàng đã được dùng cho đơn hàng khác.", orderId, false);
        }
        String rawAudit = buildSePayRawPayload(payload, txnRef);
        if (!markOrderAndTransactionPaid(tx, gatewayNo, rawAudit, now)) {
            return new WebhookResult(true, "ORDER_NOT_PENDING",
                    "Giao dịch đã được xử lý hoặc đơn hàng không còn chờ xác nhận.", orderId, false);
        }

        if (tx.getOrder() != null && tx.getOrder().getUser() != null && orderId != null) {
            notificationService.createNotification(
                    tx.getOrder().getUser().getUserId(),
                    "Thanh toán thành công #" + orderId,
                    "Đã nhận chuyển khoản VietQR cho đơn hàng #" + orderId + ". SIMMEN sẽ sớm giao hàng cho bạn.",
                    Notification.TYPE_ORDER,
                    "/orders/" + orderId);
        }
        if (emailService != null) {
            emailService.sendPaymentReceived(tx.getOrder(), gatewayNo);
        }
        log.info("Confirmed VietQR payment via webhook txnRef={} orderId={} gwNo={} amount={}",
                txnRef, orderId, gatewayNo, transferAmount);
        return new WebhookResult(true, "PAID", "Đã tự động xác nhận thanh toán VietQR thành công.", orderId, true);
    }

    private boolean matchesConfiguredAccount(String accountNumber, String subAccount) {
        String configuredDigits = digitsOnly(vietqrAccountNo);
        if (configuredDigits.isEmpty()) {
            return true;
        }
        String accDigits = digitsOnly(accountNumber);
        String subDigits = digitsOnly(subAccount);
        if (accDigits.isEmpty() && subDigits.isEmpty()) {
            return true;
        }
        return configuredDigits.equals(accDigits) || configuredDigits.equals(subDigits);
    }

    private String digitsOnly(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("\\D", "");
    }

    private String buildSePayGatewayNo(VietqrWebhookPayload payload) {
        String candidate;
        if (payload.referenceCode() != null && !payload.referenceCode().isBlank()) {
            candidate = "SEPAY-" + payload.referenceCode().trim();
        } else if (payload.id() != null) {
            candidate = "SEPAY-" + payload.id();
        } else {
            candidate = "SEPAY-WEBHOOK";
        }
        return candidate.length() > 64 ? candidate.substring(0, 64) : candidate;
    }

    private String buildSePayRawPayload(VietqrWebhookPayload payload, String matchedTxnRef) {
        StringBuilder sb = new StringBuilder("SEPAY_WEBHOOK");
        sb.append(" id=").append(payload.id());
        if (payload.gateway() != null) {
            sb.append(" gateway=").append(payload.gateway());
        }
        if (payload.transferAmount() != null) {
            sb.append(" amount=").append(payload.transferAmount());
        }
        if (payload.referenceCode() != null) {
            sb.append(" ref=").append(payload.referenceCode());
        }
        sb.append(" matched=").append(matchedTxnRef);
        if (payload.content() != null) {
            String cleanContent = payload.content().replaceAll("[\\r\\n]+", " ").trim();
            if (cleanContent.length() > 300) {
                cleanContent = cleanContent.substring(0, 300);
            }
            sb.append(" content=").append(cleanContent);
        }
        return sb.toString();
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean confirmPaymentByAdmin(Integer orderId, String adminUsername, String referenceNo, String note) {
        if (orderId == null) {
            throw new OrderNotFoundException("Không tìm thấy đơn hàng.");
        }
        Order order = orderRepository.findHeaderByOrderId(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Không tìm thấy đơn hàng."));

        if (order.getStatus() == null || order.getStatus() == Order.STATUS_CANCELLED) {
            return false;
        }
        String method = order.getPaymentMethod() != null ? order.getPaymentMethod().trim().toUpperCase(Locale.ROOT) : "";
        if (!"VIETQR".equals(method) && !"VNPAY".equals(method)) {
            return false;
        }
        if (Order.PAYMENT_PAID.equalsIgnoreCase(order.getPaymentStatus())) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();
        String cleanRef = referenceNo != null ? referenceNo.trim() : "";
        if (cleanRef.length() > 64) {
            cleanRef = cleanRef.substring(0, 64);
        }
        String gatewayNo = cleanRef.isEmpty() ? "ADMIN-MANUAL-" + orderId : cleanRef;
        String cleanAdmin = (adminUsername != null && !adminUsername.isBlank()) ? adminUsername.trim() : "admin";
        String cleanNote = note != null ? note.replaceAll("[\\r\\n]+", " ").trim() : "";
        if (cleanNote.length() > 300) {
            cleanNote = cleanNote.substring(0, 300);
        }
        String rawAudit = "ADMIN_MANUAL_CONFIRM by=" + cleanAdmin + " ref=" + gatewayNo
                + (cleanNote.isEmpty() ? "" : " note=" + cleanNote);

        int orderUpdated = orderRepository.updatePaymentStatusByAdmin(orderId);
        if (orderUpdated == 0) {
            return false;
        }

        Optional<PaymentTransaction> existingTx = paymentTxRepository.findByOrder_OrderId(orderId);
        if (existingTx.isPresent()) {
            int txUpdated = paymentTxRepository.markPaidByAdmin(orderId, gatewayNo, rawAudit, now);
            if (txUpdated == 0) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return false;
            }
        } else {
            PaymentTransaction tx = new PaymentTransaction();
            tx.setOrder(order);
            tx.setProvider(method);
            tx.setTxnRef("SM" + orderId + "_ADMIN" + UUID.randomUUID().toString().replace("-", "").substring(0, 5).toUpperCase(Locale.ROOT));
            tx.setIdempotencyKey("ADMIN-IDEMP-" + orderId + "-" + UUID.randomUUID());
            tx.setAmount(order.getTotalAmount() != null ? order.getTotalAmount() : 0L);
            tx.setStatus(PaymentTransaction.STATUS_PAID);
            tx.setGatewayTransNo(gatewayNo);
            tx.setRawPayload(rawAudit);
            tx.setExpiresAt(now.plusMinutes(PAYMENT_TTL_MINUTES));
            tx.setPaidAt(now);
            tx.setCreatedAt(now);
            paymentTxRepository.save(tx);
        }

        if (order.getUser() != null) {
            notificationService.createNotification(
                    order.getUser().getUserId(),
                    "Thanh toán đã được xác nhận #" + orderId,
                    "Quản trị viên đã đối soát và xác nhận thanh toán cho đơn hàng #" + orderId + ".",
                    Notification.TYPE_ORDER,
                    "/orders/" + orderId);
        }
        if (emailService != null) {
            emailService.sendPaymentReceived(order, gatewayNo);
        }
        log.info("Admin {} manually confirmed payment orderId={} gwNo={}", cleanAdmin, orderId, gatewayNo);
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean confirmSandboxPayment(Integer orderId, Integer ownerUserId) {
        if (!sandboxConfirmEnabled || orderId == null || ownerUserId == null) {
            return false;
        }
        Optional<PaymentTransaction> opt = paymentTxRepository.findByOrder_OrderId(orderId);
        if (opt.isEmpty()) {
            return false;
        }
        PaymentTransaction tx = opt.get();
        Order order = tx.getOrder();
        if (order == null || order.getUser() == null || !order.getUser().getUserId().equals(ownerUserId)) {
            return false;
        }
        if (!PaymentTransaction.STATUS_PENDING.equals(tx.getStatus())) {
            return PaymentTransaction.STATUS_PAID.equals(tx.getStatus());
        }
        if (markOrderAndTransactionPaid(tx, "SANDBOX-OK", "SANDBOX_CONFIRM", LocalDateTime.now())) {
            notificationService.createNotification(
                    ownerUserId,
                    "Thanh toán thành công #" + orderId,
                    "Đơn hàng #" + orderId + " đã xác nhận thanh toán thành công.",
                    Notification.TYPE_ORDER,
                    "/orders/" + orderId);
            return true;
        }
        return false;
    }

    private boolean markOrderAndTransactionPaid(PaymentTransaction tx,
                                                String gatewayNo,
                                                String rawPayload,
                                                LocalDateTime now) {
        if (tx.getExpiresAt() != null && !tx.getExpiresAt().isAfter(now)) {
            return false;
        }
        Order order = tx.getOrder();
        if (order == null || order.getStatus() == null || order.getStatus() != Order.STATUS_PENDING) {
            return false;
        }
        int txUpdated = paymentTxRepository.markPaidIfPending(tx.getTxnRef(), gatewayNo, rawPayload, now);
        if (txUpdated == 0) {
            return false;
        }
        int orderUpdated = orderRepository.updatePaymentStatus(order.getOrderId(), Order.PAYMENT_PAID);
        if (orderUpdated == 0) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return false;
        }
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    public int cancelPendingTransactionForOrder(Integer orderId, String reason) {
        if (orderId == null) {
            return 0;
        }
        return paymentTxRepository.markCancelledIfPending(orderId, reason);
    }

    @Scheduled(fixedDelay = 60_000L)
    public int cancelExpiredUnpaidOrders() {
        List<PaymentTransaction> expired = paymentTxRepository.findByStatusAndExpiresAtBefore(
                PaymentTransaction.STATUS_PENDING, LocalDateTime.now());
        int cancelledCount = 0;
        for (PaymentTransaction candidate : expired) {
            Integer txId = candidate.getPaymentTxId();
            try {
                Boolean cancelled = requiresNewTxTemplate.execute(status -> cancelSingleExpiredTransaction(txId));
                if (Boolean.TRUE.equals(cancelled)) {
                    cancelledCount++;
                }
            } catch (Exception ex) {
                log.error("Failed to auto-cancel expired paymentTxId={}: {}", txId, ex.getMessage(), ex);
            }
        }
        return cancelledCount;
    }

    private boolean cancelSingleExpiredTransaction(Integer paymentTxId) {
        if (paymentTxId == null) {
            return false;
        }
        PaymentTransaction tx = paymentTxRepository.findById(paymentTxId).orElse(null);
        if (tx == null || tx.getOrder() == null) {
            return false;
        }
        Integer orderId = tx.getOrder().getOrderId();
        int orderCancelled = orderRepository.cancelExpiredOnlineOrder(orderId);
        if (orderCancelled == 0) {
            return false;
        }
        int marked = paymentTxRepository.markExpiredIfPending(tx.getPaymentTxId(), "AUTO_EXPIRED");
        if (marked == 0) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return false;
        }
        Order order = orderRepository.findWithDetailsByOrderId(orderId).orElse(null);
        if (order == null) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return false;
        }
        inventoryService.restoreOrderStockAndVoucher(order);
        if (order.getUser() != null) {
            notificationService.createNotification(
                    order.getUser().getUserId(),
                    "Đơn hàng #" + orderId + " đã hết hạn thanh toán",
                    "Đơn hàng quá thời hạn thanh toán 15 phút đã được tự động hủy và hoàn lại tồn kho.",
                    Notification.TYPE_ORDER,
                    "/orders/" + orderId);
        }
        if (emailService != null) {
            emailService.sendOrderStatusUpdated(order);
        }
        log.info("Auto-cancelled expired online orderId={} txnRef={}", orderId, tx.getTxnRef());
        return true;
    }

    public String hmacSha512(String secretKey, String data) {
        try {
            Mac hmac512 = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretSpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            hmac512.init(secretSpec);
            byte[] result = hmac512.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(result.length * 2);
            for (byte b : result) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot compute HMAC-SHA512 signature", e);
        }
    }

    private String buildQueryString(Map<String, String> sortedParams, boolean urlEncodeValues) {
        List<String> pairs = new ArrayList<>(sortedParams.size());
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            String key = urlEncode(entry.getKey());
            String val = urlEncodeValues ? urlEncode(entry.getValue()) : entry.getValue();
            pairs.add(key + "=" + val);
        }
        return String.join("&", pairs);
    }

    private String urlEncode(String raw) {
        if (raw == null) {
            return "";
        }
        return URLEncoder.encode(raw, StandardCharsets.UTF_8);
    }
}
