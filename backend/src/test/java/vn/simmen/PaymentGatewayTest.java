package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.controller.CheckoutController;
import vn.simmen.entity.Order;
import vn.simmen.entity.PaymentTransaction;
import vn.simmen.entity.Product;
import vn.simmen.repository.OrderRepository;
import vn.simmen.repository.PaymentTransactionRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.service.PaymentGatewayService;
import vn.simmen.service.TransactionalMailListener.TransactionalEmailEvent;

@SpringBootTest
@RecordApplicationEvents
class PaymentGatewayTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentTransactionRepository paymentTxRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PaymentGatewayService paymentGatewayService;

    @Value("${simmen.payment.vnpay.hash-secret}")
    private String vnpayHashSecret;

    @Value("${simmen.payment.vnpay.tmn-code}")
    private String vnpayTmnCode;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private ApplicationEvents applicationEvents;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearCounters();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").session(session).with(csrf())
                .param("username", username)
                .param("password", password))
                .andExpect(status().is3xxRedirection());
        return session;
    }

    private void cleanupOrder(Integer orderId, Integer productId, Integer stockBefore, Integer variantStockBefore) {
        if (orderId != null) {
            jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE linkUrl = ?", "/orders/" + orderId);
            jdbcTemplate.update("DELETE FROM dbo.PaymentTransactions WHERE orderId = ?", orderId);
            jdbcTemplate.update("DELETE FROM dbo.OrderDetails WHERE orderId = ?", orderId);
            jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", orderId);
        }
        if (productId != null && variantStockBefore != null) {
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE productId = ? AND size = 'M'",
                    variantStockBefore, productId);
        }
        if (productId != null && stockBefore != null) {
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = ?", stockBefore, productId);
        }
    }

    @Test
    void vietqrCheckoutVnpayIpnAndIdempotencyShouldWork() throws Exception {
        Integer flywayV4 = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.flyway_schema_history WHERE version = '4' AND success = 1",
                Integer.class);
        assertEquals(1, flywayV4);

        Product productBefore = productRepository.findById(1).orElseThrow();
        int stockBefore = productBefore.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'",
                Integer.class);

        Integer createdOrderId = null;
        try {
            MockHttpSession session = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "1")
                    .param("size", "M")
                    .param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());

            mockMvc.perform(get("/checkout").session(session))
                    .andExpect(status().isOk());
            String checkoutToken = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            assertNotNull(checkoutToken);

            MvcResult checkoutRes = mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", checkoutToken)
                    .param("receiverName", "Hoàng Thuyên Test")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyễn Huệ, TP. Huế")
                    .param("paymentMethod", "VIETQR"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", startsWith("/payment/")))
                    .andReturn();

            String location = checkoutRes.getResponse().getRedirectedUrl();
            assertNotNull(location);
            createdOrderId = Integer.valueOf(location.substring("/payment/".length()));

            mockMvc.perform(get("/payment/" + createdOrderId).session(session)
                            .header("Host", "evil.attacker.com")
                            .header("X-Forwarded-Host", "phish.example.net"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("img.vietqr.io")))
                    .andExpect(content().string(containsString("MB-0349901691")))
                    .andExpect(content().string(containsString("data-payment-countdown")))
                    .andExpect(content().string(containsString("localhost%3A8080")))
                    .andExpect(content().string(not(containsString("evil.attacker.com"))))
                    .andExpect(content().string(not(containsString("phish.example.net"))));

            PaymentTransaction tx = paymentTxRepository.findByOrder_OrderId(createdOrderId).orElseThrow();
            assertEquals("PENDING", tx.getStatus());

            // 1. Invalid signature -> RspCode 97
            mockMvc.perform(get("/api/payments/vnpay-ipn")
                    .param("vnp_TxnRef", tx.getTxnRef())
                    .param("vnp_Amount", String.valueOf(tx.getAmount() * 100L))
                    .param("vnp_ResponseCode", "00")
                    .param("vnp_SecureHash", "deadbeef"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.RspCode").value("97"));

            // 2. Valid signed VNPay IPN -> RspCode 00 & order becomes PAID
            Map<String, String> vnpParams = new TreeMap<>();
            vnpParams.put("vnp_Amount", String.valueOf(tx.getAmount() * 100L));
            vnpParams.put("vnp_Command", "pay");
            vnpParams.put("vnp_ResponseCode", "00");
            vnpParams.put("vnp_TmnCode", vnpayTmnCode);
            vnpParams.put("vnp_TransactionNo", "14998877");
            vnpParams.put("vnp_TxnRef", tx.getTxnRef());
            vnpParams.put("vnp_Version", "2.1.0");

            String hashData = vnpParams.entrySet().stream()
                    .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                            + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            String validHash = paymentGatewayService.hmacSha512(vnpayHashSecret, hashData);

            MockHttpServletRequestBuilder ipnReq = get("/api/payments/vnpay-ipn");
            for (Map.Entry<String, String> e : vnpParams.entrySet()) {
                ipnReq.param(e.getKey(), e.getValue());
            }
            ipnReq.param("vnp_SecureHash", validHash);

            mockMvc.perform(ipnReq)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.RspCode").value("00"));

            Order paidOrder = orderRepository.findById(createdOrderId).orElseThrow();
            assertEquals(Order.PAYMENT_PAID, paidOrder.getPaymentStatus());

            // 3. Duplicate IPN -> idempotent RspCode 02
            MockHttpServletRequestBuilder dupReq = get("/api/payments/vnpay-ipn");
            for (Map.Entry<String, String> e : vnpParams.entrySet()) {
                dupReq.param(e.getKey(), e.getValue());
            }
            dupReq.param("vnp_SecureHash", validHash);

            mockMvc.perform(dupReq)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.RspCode").value("02"));
        } finally {
            cleanupOrder(createdOrderId, 1, stockBefore, variantStockBefore);
        }
    }

    @Test
    void expiredOnlineOrderShouldAutoCancelAndRestoreStock() throws Exception {
        Product productBefore = productRepository.findById(2).orElseThrow();
        int stockBefore = productBefore.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 2 AND size = 'M'",
                Integer.class);

        Integer createdOrderId = null;
        try {
            MockHttpSession session = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "2")
                    .param("size", "M")
                    .param("quantity", "2"))
                    .andExpect(status().is3xxRedirection());

            mockMvc.perform(get("/checkout").session(session))
                    .andExpect(status().isOk());
            String checkoutToken = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            assertNotNull(checkoutToken);

            MvcResult checkoutRes = mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", checkoutToken)
                    .param("receiverName", "Hoàng Thuyên Expire")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyễn Huệ, TP. Huế")
                    .param("paymentMethod", "VNPAY"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();

            String location = checkoutRes.getResponse().getRedirectedUrl();
            assertNotNull(location);
            createdOrderId = Integer.valueOf(location.substring("/payment/".length()));

            Product afterOrder = productRepository.findById(2).orElseThrow();
            assertEquals(stockBefore - 2, afterOrder.getStock());

            jdbcTemplate.update("UPDATE dbo.PaymentTransactions SET expiresAt = ? WHERE orderId = ?",
                    LocalDateTime.now().minusMinutes(20), createdOrderId);

            int cancelled = paymentGatewayService.cancelExpiredUnpaidOrders();
            assertTrue(cancelled >= 1);

            Order cancelledOrder = orderRepository.findById(createdOrderId).orElseThrow();
            assertEquals(Order.STATUS_CANCELLED, cancelledOrder.getStatus());
            assertEquals(Order.PAYMENT_EXPIRED, cancelledOrder.getPaymentStatus());

            Product afterRestore = productRepository.findById(2).orElseThrow();
            assertEquals(stockBefore, afterRestore.getStock());
            Integer variantAfterRestore = jdbcTemplate.queryForObject(
                    "SELECT stock FROM dbo.ProductVariants WHERE productId = 2 AND size = 'M'",
                    Integer.class);
            assertEquals(variantStockBefore, variantAfterRestore);
        } finally {
            cleanupOrder(createdOrderId, 2, stockBefore, variantStockBefore);
        }
    }

    @Test
    void vnpayReturnAndSandboxConfirmShouldEnforceIdorAndSignatureChecks() throws Exception {
        Product productBefore = productRepository.findById(1).orElseThrow();
        int stockBefore = productBefore.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'",
                Integer.class);
        Integer createdOrderId = null;

        try {
            MockHttpSession ownerSession = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(ownerSession).with(csrf())
                    .param("productId", "1").param("size", "M").param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/checkout").session(ownerSession)).andExpect(status().isOk());
            String checkoutToken = (String) ownerSession.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);

            MvcResult res = mockMvc.perform(post("/checkout").session(ownerSession).with(csrf())
                    .param("checkoutToken", checkoutToken)
                    .param("receiverName", "VNPay Return Owner")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyễn Huệ, TP. Huế")
                    .param("paymentMethod", "VNPAY"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            createdOrderId = Integer.valueOf(res.getResponse().getRedirectedUrl().substring("/payment/".length()));
            PaymentTransaction tx = paymentTxRepository.findByOrder_OrderId(createdOrderId).orElseThrow();

            // 1. IDOR: foreign customer cannot view payment page or trigger sandbox-confirm
            MockHttpSession foreignSession = loginAs("minhquan", "123");
            mockMvc.perform(get("/payment/" + createdOrderId).session(foreignSession))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", "/orders?error=not_found"));

            mockMvc.perform(post("/payment/" + createdOrderId + "/sandbox-confirm")
                            .session(foreignSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", "/payment/" + createdOrderId + "?error=cannot_confirm"));
            assertEquals(Order.PAYMENT_PENDING, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());

            // 2. Tampered signature on vnpay-return rejects payment cleanly without leaking orderId
            mockMvc.perform(get("/api/payments/vnpay-return")
                    .param("vnp_TxnRef", tx.getTxnRef())
                    .param("vnp_Amount", String.valueOf(tx.getAmount() * 100L))
                    .param("vnp_ResponseCode", "00")
                    .param("vnp_SecureHash", "tampered_hash"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", "/orders?error=payment_failed"));
            assertEquals(Order.PAYMENT_PENDING, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());

            // 2b. Valid signed failed response code (e.g. user cancelled '24') redirects to /payment/{id}?error=payment_failed
            Map<String, String> failParams = new TreeMap<>();
            failParams.put("vnp_Amount", String.valueOf(tx.getAmount() * 100L));
            failParams.put("vnp_Command", "pay");
            failParams.put("vnp_ResponseCode", "24");
            failParams.put("vnp_TmnCode", vnpayTmnCode);
            failParams.put("vnp_TransactionNo", "15000000");
            failParams.put("vnp_TxnRef", tx.getTxnRef());
            failParams.put("vnp_Version", "2.1.0");
            String failHashData = failParams.entrySet().stream()
                    .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                            + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            String failHash = paymentGatewayService.hmacSha512(vnpayHashSecret, failHashData);
            MockHttpServletRequestBuilder failReturn = get("/api/payments/vnpay-return");
            for (Map.Entry<String, String> e : failParams.entrySet()) {
                failReturn.param(e.getKey(), e.getValue());
            }
            failReturn.param("vnp_SecureHash", failHash);
            mockMvc.perform(failReturn)
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", "/payment/" + createdOrderId + "?error=payment_failed"));
            assertEquals(Order.PAYMENT_PENDING, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());

            // 3. Unknown TxnRef on vnpay-return redirects safely to /orders?error=payment_failed
            mockMvc.perform(get("/api/payments/vnpay-return")
                    .param("vnp_TxnRef", "UNKNOWN_TX_REF")
                    .param("vnp_Amount", "10000")
                    .param("vnp_ResponseCode", "00")
                    .param("vnp_SecureHash", "deadbeef"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", "/orders?error=payment_failed"));

            // 4. Valid signed vnpay-return settles order cleanly
            Map<String, String> vnpParams = new TreeMap<>();
            vnpParams.put("vnp_Amount", String.valueOf(tx.getAmount() * 100L));
            vnpParams.put("vnp_Command", "pay");
            vnpParams.put("vnp_ResponseCode", "00");
            vnpParams.put("vnp_TmnCode", vnpayTmnCode);
            vnpParams.put("vnp_TransactionNo", "15000001");
            vnpParams.put("vnp_TxnRef", tx.getTxnRef());
            vnpParams.put("vnp_Version", "2.1.0");
            String hashData = vnpParams.entrySet().stream()
                    .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                            + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            String validHash = paymentGatewayService.hmacSha512(vnpayHashSecret, hashData);

            MockHttpServletRequestBuilder validReturn = get("/api/payments/vnpay-return");
            for (Map.Entry<String, String> e : vnpParams.entrySet()) {
                validReturn.param(e.getKey(), e.getValue());
            }
            validReturn.param("vnp_SecureHash", validHash);
            mockMvc.perform(validReturn)
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", "/orders/" + createdOrderId + "?msg=payment_paid"));
            assertEquals(Order.PAYMENT_PAID, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());
        } finally {
            cleanupOrder(createdOrderId, 1, stockBefore, variantStockBefore);
        }
    }

    @Test
    void paymentStatusApiIpnAmountExpiredAndDisabledSandboxShouldEnforceGuards() throws Exception {
        Product productBefore = productRepository.findById(1).orElseThrow();
        int stockBefore = productBefore.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'",
                Integer.class);
        Integer createdOrderId = null;

        try {
            MockHttpSession ownerSession = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(ownerSession).with(csrf())
                    .param("productId", "1").param("size", "M").param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/checkout").session(ownerSession)).andExpect(status().isOk());
            String checkoutToken = (String) ownerSession.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);

            MvcResult res = mockMvc.perform(post("/checkout").session(ownerSession).with(csrf())
                    .param("checkoutToken", checkoutToken)
                    .param("receiverName", "Payment Edge Buyer")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyễn Huệ, TP. Huế")
                    .param("paymentMethod", "VIETQR"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            createdOrderId = Integer.valueOf(res.getResponse().getRedirectedUrl().substring("/payment/".length()));
            PaymentTransaction tx = paymentTxRepository.findByOrder_OrderId(createdOrderId).orElseThrow();

            // 1. /api/payments/{orderId}/status enforces auth (401), IDOR (404), and owner visibility (200)
            mockMvc.perform(get("/api/payments/" + createdOrderId + "/status"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));

            MockHttpSession foreignSession = loginAs("minhquan", "123");
            mockMvc.perform(get("/api/payments/" + createdOrderId + "/status").session(foreignSession))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));

            mockMvc.perform(get("/api/payments/" + createdOrderId + "/status").session(ownerSession))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderId").value(createdOrderId))
                    .andExpect(jsonPath("$.orderStatus").value(Order.STATUS_PENDING))
                    .andExpect(jsonPath("$.paymentStatus").value(Order.PAYMENT_PENDING))
                    .andExpect(jsonPath("$.paymentStatusLabel").value("Chờ thanh toán"));

            // 2. When simmen.payment.sandbox-confirm-enabled=false, UI hides sandbox confirm & POST rejects it
            try {
                ReflectionTestUtils.setField(paymentGatewayService, "sandboxConfirmEnabled", false);
                mockMvc.perform(get("/payment/" + createdOrderId).session(ownerSession))
                        .andExpect(status().isOk())
                        .andExpect(content().string(not(containsString("/sandbox-confirm"))));

                mockMvc.perform(post("/payment/" + createdOrderId + "/sandbox-confirm")
                                .session(ownerSession).with(csrf()))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(header().string("Location", "/payment/" + createdOrderId + "?error=cannot_confirm"));
                assertEquals(Order.PAYMENT_PENDING, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());
            } finally {
                ReflectionTestUtils.setField(paymentGatewayService, "sandboxConfirmEnabled", true);
            }

            // 3. Valid signed IPN with mismatched vnp_Amount returns RspCode 04
            Map<String, String> badAmountParams = new TreeMap<>();
            badAmountParams.put("vnp_Amount", String.valueOf(tx.getAmount() * 100L + 1000L));
            badAmountParams.put("vnp_Command", "pay");
            badAmountParams.put("vnp_ResponseCode", "00");
            badAmountParams.put("vnp_TmnCode", vnpayTmnCode);
            badAmountParams.put("vnp_TransactionNo", "15009998");
            badAmountParams.put("vnp_TxnRef", tx.getTxnRef());
            badAmountParams.put("vnp_Version", "2.1.0");
            String badAmountHashData = badAmountParams.entrySet().stream()
                    .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                            + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            String badAmountHash = paymentGatewayService.hmacSha512(vnpayHashSecret, badAmountHashData);
            MockHttpServletRequestBuilder badAmountReq = get("/api/payments/vnpay-ipn");
            badAmountParams.forEach(badAmountReq::param);
            badAmountReq.param("vnp_SecureHash", badAmountHash);

            mockMvc.perform(badAmountReq)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.RspCode").value("04"));
            assertEquals(Order.PAYMENT_PENDING, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());

            // 4. Valid signed IPN on EXPIRED transaction returns RspCode 02 without flipping PAID
            jdbcTemplate.update("UPDATE dbo.PaymentTransactions SET expiresAt = ? WHERE orderId = ?",
                    LocalDateTime.now().minusMinutes(20), createdOrderId);
            assertTrue(paymentGatewayService.cancelExpiredUnpaidOrders() >= 1);

            Map<String, String> expiredIpnParams = new TreeMap<>();
            expiredIpnParams.put("vnp_Amount", String.valueOf(tx.getAmount() * 100L));
            expiredIpnParams.put("vnp_Command", "pay");
            expiredIpnParams.put("vnp_ResponseCode", "00");
            expiredIpnParams.put("vnp_TmnCode", vnpayTmnCode);
            expiredIpnParams.put("vnp_TransactionNo", "15009999");
            expiredIpnParams.put("vnp_TxnRef", tx.getTxnRef());
            expiredIpnParams.put("vnp_Version", "2.1.0");
            String expiredHashData = expiredIpnParams.entrySet().stream()
                    .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                            + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            String expiredHash = paymentGatewayService.hmacSha512(vnpayHashSecret, expiredHashData);
            MockHttpServletRequestBuilder expiredReq = get("/api/payments/vnpay-ipn");
            expiredIpnParams.forEach(expiredReq::param);
            expiredReq.param("vnp_SecureHash", expiredHash);

            mockMvc.perform(expiredReq)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.RspCode").value("02"));
            assertEquals(Order.PAYMENT_EXPIRED, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());
        } finally {
            cleanupOrder(createdOrderId, 1, stockBefore, variantStockBefore);
        }
    }

    @Test
    void cancelExpiredUnpaidOrdersShouldIsolateTransactionsAcrossMultipleOrders() throws Exception {
        Transactional outerTx = PaymentGatewayService.class
                .getMethod("cancelExpiredUnpaidOrders")
                .getAnnotation(Transactional.class);
        assertEquals(null, outerTx, "Batch expiry loop must not share a single @Transactional boundary");

        Product p2Before = productRepository.findById(2).orElseThrow();
        int stockBefore = p2Before.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 2 AND size = 'M'", Integer.class);
        Integer orderId1 = null;
        Integer orderId2 = null;
        try {
            MockHttpSession session = loginAs("thuyen", "123");
            for (int idx = 0; idx < 2; idx++) {
                mockMvc.perform(post("/cart/add").session(session).with(csrf())
                        .param("productId", "2").param("size", "M").param("quantity", "1"))
                        .andExpect(status().is3xxRedirection());
                mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
                String token = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
                MvcResult res = mockMvc.perform(post("/checkout").session(session).with(csrf())
                        .param("checkoutToken", token)
                        .param("receiverName", "Batch Expire " + idx)
                        .param("receiverPhone", "0901234567")
                        .param("shippingAddress", "120 Nguyen Hue")
                        .param("paymentMethod", "VIETQR"))
                        .andExpect(status().is3xxRedirection())
                        .andReturn();
                Integer oid = Integer.valueOf(res.getResponse().getRedirectedUrl().substring("/payment/".length()));
                if (idx == 0) {
                    orderId1 = oid;
                } else {
                    orderId2 = oid;
                }
            }

            jdbcTemplate.update("UPDATE dbo.PaymentTransactions SET expiresAt = ? WHERE orderId IN (?, ?)",
                    LocalDateTime.now().minusMinutes(20), orderId1, orderId2);

            int cancelled = paymentGatewayService.cancelExpiredUnpaidOrders();
            assertTrue(cancelled >= 2);
            assertEquals(Order.STATUS_CANCELLED, orderRepository.findById(orderId1).orElseThrow().getStatus());
            assertEquals(Order.STATUS_CANCELLED, orderRepository.findById(orderId2).orElseThrow().getStatus());
            assertEquals(stockBefore, productRepository.findById(2).orElseThrow().getStock());

            mockMvc.perform(get("/payment/" + orderId1).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("data-payment-qr-panel"))))
                    .andExpect(content().string(not(containsString("data-vnpay-link"))));
        } finally {
            cleanupOrder(orderId1, 2, stockBefore, variantStockBefore);
            cleanupOrder(orderId2, 2, stockBefore, variantStockBefore);
        }
    }

    @Test
    void expiredPendingTransactionShouldBeRejectedBeforeSchedulerRuns() throws Exception {
        Product p2Before = productRepository.findById(2).orElseThrow();
        int stockBefore = p2Before.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 2 AND size = 'M'", Integer.class);
        Integer createdOrderId = null;

        try {
            MockHttpSession session = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "2").param("size", "M").param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
            String token = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            MvcResult res = mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", token)
                    .param("receiverName", "Late Expiry Guard")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyen Hue")
                    .param("paymentMethod", "VIETQR"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            createdOrderId = Integer.valueOf(res.getResponse().getRedirectedUrl().substring("/payment/".length()));

            // Expire expiresAt directly in DB while status is STILL PENDING (before scheduler fires)
            jdbcTemplate.update("UPDATE dbo.PaymentTransactions SET expiresAt = ? WHERE orderId = ?",
                    LocalDateTime.now().minusMinutes(1), createdOrderId);

            PaymentTransaction tx = paymentTxRepository.findByOrder_OrderId(createdOrderId).orElseThrow();
            assertEquals(PaymentTransaction.STATUS_PENDING, tx.getStatus());

            // 1. Sandbox confirm endpoint & service call must reject expired PENDING tx
            assertTrue(!paymentGatewayService.confirmSandboxPayment(createdOrderId, 2));
            mockMvc.perform(post("/payment/" + createdOrderId + "/sandbox-confirm").session(session).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/payment/" + createdOrderId + "?error=cannot_confirm"));

            // 2. Signed VNPay IPN must also reject expired PENDING tx with RspCode=02
            Map<String, String> vnpParams = new TreeMap<>();
            vnpParams.put("vnp_Amount", String.valueOf(tx.getAmount() * 100L));
            vnpParams.put("vnp_Command", "pay");
            vnpParams.put("vnp_ResponseCode", "00");
            vnpParams.put("vnp_TmnCode", vnpayTmnCode);
            vnpParams.put("vnp_TransactionNo", "14990011");
            vnpParams.put("vnp_TxnRef", tx.getTxnRef());
            vnpParams.put("vnp_Version", "2.1.0");
            String hashData = vnpParams.entrySet().stream()
                    .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                            + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            String validHash = paymentGatewayService.hmacSha512(vnpayHashSecret, hashData);

            MockHttpServletRequestBuilder ipnReq = get("/api/payments/vnpay-ipn");
            for (Map.Entry<String, String> e : vnpParams.entrySet()) {
                ipnReq.param(e.getKey(), e.getValue());
            }
            ipnReq.param("vnp_SecureHash", validHash);
            mockMvc.perform(ipnReq)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.RspCode").value("02"))
                    .andExpect(jsonPath("$.Message").value("Order payment expired"));

            assertEquals(PaymentTransaction.STATUS_PENDING,
                    paymentTxRepository.findByOrder_OrderId(createdOrderId).orElseThrow().getStatus());
            Order unchangedOrder = orderRepository.findById(createdOrderId).orElseThrow();
            assertEquals(Order.STATUS_PENDING, unchangedOrder.getStatus());
            assertEquals(Order.PAYMENT_PENDING, unchangedOrder.getPaymentStatus());
        } finally {
            cleanupOrder(createdOrderId, 2, stockBefore, variantStockBefore);
        }
    }

    @Test
    void cancellingOnlineOrderShouldSyncPaymentStatusAndRejectCancellingPaidOrder() throws Exception {
        Product p2Before = productRepository.findById(2).orElseThrow();
        int stockBefore = p2Before.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 2 AND size = 'M'", Integer.class);
        Integer custOrderId = null;
        Integer paidOrderId = null;
        Integer adminOrderId = null;

        try {
            MockHttpSession session = loginAs("thuyen", "123");

            // 1. Customer places VIETQR order & cancels it -> Order.paymentStatus & PaymentTransaction.status become CANCELLED
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "2").param("size", "M").param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
            String token1 = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            MvcResult res1 = mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", token1)
                    .param("receiverName", "Cancel Online Test")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyen Hue")
                    .param("paymentMethod", "VIETQR"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            custOrderId = Integer.valueOf(res1.getResponse().getRedirectedUrl().substring("/payment/".length()));

            mockMvc.perform(post("/orders/" + custOrderId + "/cancel").session(session).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/orders?msg=cancelled"));

            Order cancelledByCustomer = orderRepository.findById(custOrderId).orElseThrow();
            assertEquals(Order.STATUS_CANCELLED, cancelledByCustomer.getStatus());
            assertEquals(Order.PAYMENT_CANCELLED, cancelledByCustomer.getPaymentStatus());
            assertEquals(PaymentTransaction.STATUS_CANCELLED,
                    paymentTxRepository.findByOrder_OrderId(custOrderId).orElseThrow().getStatus());
            assertTrue(!paymentGatewayService.confirmSandboxPayment(custOrderId, 2));
            mockMvc.perform(get("/payment/" + custOrderId).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("Đơn hàng và giao dịch đã bị hủy")));

            // 2. Customer places VIETQR order, pays it -> isCancellable() is false & cancel endpoint rejects
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "2").param("size", "M").param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
            String token2 = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            MvcResult res2 = mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", token2)
                    .param("receiverName", "Paid Cancel Guard")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyen Hue")
                    .param("paymentMethod", "VIETQR"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            paidOrderId = Integer.valueOf(res2.getResponse().getRedirectedUrl().substring("/payment/".length()));
            assertTrue(paymentGatewayService.confirmSandboxPayment(paidOrderId, 2));

            Order paidOrder = orderRepository.findById(paidOrderId).orElseThrow();
            assertEquals(Order.PAYMENT_PAID, paidOrder.getPaymentStatus());
            assertTrue(!paidOrder.isCancellable());

            mockMvc.perform(post("/orders/" + paidOrderId + "/cancel").session(session).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/orders/" + paidOrderId + "?error=cannot_cancel"));

            Order stillPendingPaid = orderRepository.findById(paidOrderId).orElseThrow();
            assertEquals(Order.STATUS_PENDING, stillPendingPaid.getStatus());
            assertEquals(Order.PAYMENT_PAID, stillPendingPaid.getPaymentStatus());

            // 3. Admin cancels a PENDING online order -> syncs paymentStatus & PaymentTransaction to CANCELLED
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "2").param("size", "M").param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
            String token3 = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            MvcResult res3 = mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", token3)
                    .param("receiverName", "Admin Cancel Online")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyen Hue")
                    .param("paymentMethod", "VNPAY"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            adminOrderId = Integer.valueOf(res3.getResponse().getRedirectedUrl().substring("/payment/".length()));

            MockHttpSession adminSession = loginAs("admin", "123");
            mockMvc.perform(post("/admin/orders/" + adminOrderId + "/status").session(adminSession).with(csrf())
                    .param("status", String.valueOf(Order.STATUS_CANCELLED)))
                    .andExpect(status().is3xxRedirection());

            Order cancelledByAdmin = orderRepository.findById(adminOrderId).orElseThrow();
            assertEquals(Order.STATUS_CANCELLED, cancelledByAdmin.getStatus());
            assertEquals(Order.PAYMENT_CANCELLED, cancelledByAdmin.getPaymentStatus());
            assertEquals(PaymentTransaction.STATUS_CANCELLED,
                    paymentTxRepository.findByOrder_OrderId(adminOrderId).orElseThrow().getStatus());
        } finally {
            cleanupOrder(adminOrderId, 2, stockBefore, variantStockBefore);
            cleanupOrder(paidOrderId, 2, stockBefore, variantStockBefore);
            cleanupOrder(custOrderId, 2, stockBefore, variantStockBefore);
        }
    }

    @Test
    void vietqrSePayWebhookShouldValidateAuthParseFlexibleContentAndSettleIdempotently() throws Exception {
        Product p1Before = productRepository.findById(1).orElseThrow();
        int stockBefore = p1Before.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'", Integer.class);
        Integer createdOrderId = null;

        try {
            MockHttpSession session = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "1").param("size", "M").param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
            String token = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            MvcResult res = mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", token)
                    .param("receiverName", "SePay Buyer")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyen Hue")
                    .param("paymentMethod", "VIETQR"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            createdOrderId = Integer.valueOf(res.getResponse().getRedirectedUrl().substring("/payment/".length()));
            PaymentTransaction tx = paymentTxRepository.findByOrder_OrderId(createdOrderId).orElseThrow();
            String strippedRef = tx.getTxnRef().replace("_", "");

            // 1. Missing/invalid webhook secret -> 401
            ReflectionTestUtils.setField(paymentGatewayService, "vietqrWebhookSecret", "test_sepay_secret_2026");
            mockMvc.perform(post("/api/v1/payments/vietqr-webhook")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Apikey wrong_secret")
                    .content("{\"id\":101,\"transferType\":\"in\",\"transferAmount\":" + tx.getAmount() + "}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.success").value(false));

            // 2. Outgoing transfer -> 200 IGNORED_OUTGOING, stays PENDING
            mockMvc.perform(post("/api/v1/payments/vietqr-webhook")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Apikey test_sepay_secret_2026")
                    .content("{\"id\":102,\"transferType\":\"out\",\"accountNumber\":\"0349901691\",\"transferAmount\":"
                            + tx.getAmount() + ",\"content\":\"SIMMEN " + tx.getTxnRef() + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("IGNORED_OUTGOING"))
                    .andExpect(jsonPath("$.paid").value(false));
            assertEquals(Order.PAYMENT_PENDING, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());

            // 3. Account mismatch -> 200 IGNORED_ACCOUNT_MISMATCH
            mockMvc.perform(post("/api/v1/payments/vietqr-webhook")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Apikey test_sepay_secret_2026")
                    .content("{\"id\":103,\"transferType\":\"in\",\"accountNumber\":\"9999999999\",\"transferAmount\":"
                            + tx.getAmount() + ",\"content\":\"SIMMEN " + tx.getTxnRef() + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("IGNORED_ACCOUNT_MISMATCH"))
                    .andExpect(jsonPath("$.paid").value(false));

            // 4. Insufficient amount -> 200 INSUFFICIENT_AMOUNT, stays PENDING
            mockMvc.perform(post("/api/v1/payments/vietqr-webhook")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Apikey test_sepay_secret_2026")
                    .content("{\"id\":104,\"transferType\":\"in\",\"accountNumber\":\"0349901691\",\"transferAmount\":"
                            + Math.max(1000L, tx.getAmount() - 1000L) + ",\"content\":\"SIMMEN " + tx.getTxnRef() + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("INSUFFICIENT_AMOUNT"))
                    .andExpect(jsonPath("$.paid").value(false));
            assertEquals(Order.PAYMENT_PENDING, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());

            // 5. Valid webhook with underscore stripped by bank -> 200 PAID
            mockMvc.perform(post("/api/v1/payments/vietqr-webhook")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Apikey test_sepay_secret_2026")
                    .content("{\"id\":105,\"gateway\":\"MBBank\",\"accountNumber\":\"0349901691\",\"transferType\":\"in\",\"transferAmount\":"
                            + tx.getAmount() + ",\"referenceCode\":\"FT2634800001\",\"content\":\"MBVCB.12345.SIMMEN "
                            + strippedRef + ".CT\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.status").value("PAID"))
                    .andExpect(jsonPath("$.paid").value(true))
                    .andExpect(jsonPath("$.orderId").value(createdOrderId));

            Order paidOrder = orderRepository.findById(createdOrderId).orElseThrow();
            assertEquals(Order.PAYMENT_PAID, paidOrder.getPaymentStatus());
            PaymentTransaction paidTx = paymentTxRepository.findByOrder_OrderId(createdOrderId).orElseThrow();
            assertEquals(PaymentTransaction.STATUS_PAID, paidTx.getStatus());
            assertEquals("SEPAY-FT2634800001", paidTx.getGatewayTransNo());

            // 6. Duplicate webhook -> 200 ALREADY_PAID (idempotent)
            mockMvc.perform(post("/api/v1/payments/vietqr-webhook")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Apikey test_sepay_secret_2026")
                    .content("{\"id\":105,\"gateway\":\"MBBank\",\"accountNumber\":\"0349901691\",\"transferType\":\"in\",\"transferAmount\":"
                            + tx.getAmount() + ",\"referenceCode\":\"FT2634800001\",\"content\":\"SIMMEN " + strippedRef + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("ALREADY_PAID"))
                    .andExpect(jsonPath("$.paid").value(true));
        } finally {
            ReflectionTestUtils.setField(paymentGatewayService, "vietqrWebhookSecret", "");
            cleanupOrder(createdOrderId, 1, stockBefore, variantStockBefore);
        }
    }

    @Test
    void vnpayIpnShouldRejectNonZeroTransactionStatus() throws Exception {
        Product p1Before = productRepository.findById(1).orElseThrow();
        int stockBefore = p1Before.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'", Integer.class);
        Integer createdOrderId = null;

        try {
            MockHttpSession session = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(session).with(csrf())
                    .param("productId", "1").param("size", "M").param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
            String token = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            MvcResult res = mockMvc.perform(post("/checkout").session(session).with(csrf())
                    .param("checkoutToken", token)
                    .param("receiverName", "VNPay TxStatus Guard")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyen Hue")
                    .param("paymentMethod", "VNPAY"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            createdOrderId = Integer.valueOf(res.getResponse().getRedirectedUrl().substring("/payment/".length()));
            PaymentTransaction tx = paymentTxRepository.findByOrder_OrderId(createdOrderId).orElseThrow();

            Map<String, String> params = new TreeMap<>();
            params.put("vnp_Amount", String.valueOf(tx.getAmount() * 100L));
            params.put("vnp_Command", "pay");
            params.put("vnp_ResponseCode", "00");
            params.put("vnp_TransactionStatus", "01");
            params.put("vnp_TmnCode", vnpayTmnCode);
            params.put("vnp_TransactionNo", "15009977");
            params.put("vnp_TxnRef", tx.getTxnRef());
            params.put("vnp_Version", "2.1.0");
            String hashData = params.entrySet().stream()
                    .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                            + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            String validHash = paymentGatewayService.hmacSha512(vnpayHashSecret, hashData);

            MockHttpServletRequestBuilder req = get("/api/payments/vnpay-ipn");
            params.forEach(req::param);
            req.param("vnp_SecureHash", validHash);

            mockMvc.perform(req)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.RspCode").value("00"))
                    .andExpect(jsonPath("$.Message").value("Payment Not Successful"));
            assertEquals(Order.PAYMENT_PENDING, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());
        } finally {
            cleanupOrder(createdOrderId, 1, stockBefore, variantStockBefore);
        }
    }

    @Test
    void adminManualPaymentConfirmShouldSettleOnlineOrderAndEnforceAdminRole() throws Exception {
        Product p1Before = productRepository.findById(1).orElseThrow();
        int stockBefore = p1Before.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'", Integer.class);
        Integer createdOrderId = null;

        try {
            MockHttpSession customerSession = loginAs("thuyen", "123");
            mockMvc.perform(post("/cart/add").session(customerSession).with(csrf())
                    .param("productId", "1").param("size", "M").param("quantity", "1"))
                    .andExpect(status().is3xxRedirection());
            mockMvc.perform(get("/checkout").session(customerSession)).andExpect(status().isOk());
            String token = (String) customerSession.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
            MvcResult res = mockMvc.perform(post("/checkout").session(customerSession).with(csrf())
                    .param("checkoutToken", token)
                    .param("receiverName", "Manual Reconcile")
                    .param("receiverPhone", "0901234567")
                    .param("shippingAddress", "120 Nguyen Hue")
                    .param("paymentMethod", "VIETQR"))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();
            createdOrderId = Integer.valueOf(res.getResponse().getRedirectedUrl().substring("/payment/".length()));

            // 1. Customer cannot confirm payment via admin API -> 403
            mockMvc.perform(post("/api/v1/admin/orders/" + createdOrderId + "/confirm-payment")
                    .session(customerSession).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"referenceNo\":\"FT999\",\"note\":\"hack\"}"))
                    .andExpect(status().isForbidden());

            // 2. Admin manually confirms payment -> 200 PAID & canAdminConfirmPayment becomes false
            MockHttpSession adminSession = loginAs("admin", "123");
            mockMvc.perform(post("/api/v1/admin/orders/" + createdOrderId + "/confirm-payment")
                    .session(adminSession).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"referenceNo\":\"FT26348999999\",\"note\":\"Khach chuyen sai noi dung\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.paymentStatus").value("PAID"))
                    .andExpect(jsonPath("$.data.paymentGatewayTransNo").value("FT26348999999"))
                    .andExpect(jsonPath("$.data.canAdminConfirmPayment").value(false));

            assertEquals(Order.PAYMENT_PAID, orderRepository.findById(createdOrderId).orElseThrow().getPaymentStatus());
            assertEquals("FT26348999999",
                    paymentTxRepository.findByOrder_OrderId(createdOrderId).orElseThrow().getGatewayTransNo());

            // 3. Re-confirming already paid order -> 409 Conflict
            mockMvc.perform(post("/api/v1/admin/orders/" + createdOrderId + "/confirm-payment")
                    .session(adminSession).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
                    .andExpect(status().isConflict());
        } finally {
            cleanupOrder(createdOrderId, 1, stockBefore, variantStockBefore);
        }
    }

    @Test
    void paymentGatewayConfigGuardShouldAllowVietqrOnlyWhenVnpayDisabled() {
        var txManager = org.mockito.Mockito.mock(org.springframework.transaction.PlatformTransactionManager.class);
        var service = new PaymentGatewayService(null, null, null, null, txManager);
        ReflectionTestUtils.setField(service, "sandboxConfirmEnabled", false);
        ReflectionTestUtils.setField(service, "vnpayEnabled", false);
        ReflectionTestUtils.setField(service, "vnpayTmnCode", "");
        ReflectionTestUtils.setField(service, "vnpayHashSecret", "");
        ReflectionTestUtils.setField(service, "vietqrBankId", "MB");
        ReflectionTestUtils.setField(service, "vietqrAccountNo", "0349901691");

        // Passes cleanly when VNPay is disabled and VietQR account is present
        service.validatePaymentConfiguration();
        assertFalse(service.isVnpayEnabled());

        // Blank VietQR account must fail fast
        ReflectionTestUtils.setField(service, "vietqrAccountNo", "   ");
        assertThrows(IllegalStateException.class, service::validatePaymentConfiguration);
    }

    @Test
    void sepayDuplicateGatewayRefShouldBeRejectedAndPaymentEmailsShouldBePublished() throws Exception {
        Product p1Before = productRepository.findById(1).orElseThrow();
        int stockBefore = p1Before.getStock();
        Integer variantStockBefore = jdbcTemplate.queryForObject(
                "SELECT stock FROM dbo.ProductVariants WHERE productId = 1 AND size = 'M'", Integer.class);
        Integer orderId1 = null;
        Integer orderId2 = null;
        Integer orderId3 = null;

        try {
            MockHttpSession session = loginAs("thuyen", "123");
            Integer[] createdIds = new Integer[3];
            for (int i = 0; i < 3; i++) {
                mockMvc.perform(post("/cart/add").session(session).with(csrf())
                        .param("productId", "1").param("size", "M").param("quantity", "1"))
                        .andExpect(status().is3xxRedirection());
                mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
                String token = (String) session.getAttribute(CheckoutController.CHECKOUT_TOKEN_SESSION_KEY);
                MvcResult res = mockMvc.perform(post("/checkout").session(session).with(csrf())
                        .param("checkoutToken", token)
                        .param("receiverName", "SePay Email Guard " + i)
                        .param("receiverPhone", "0901234567")
                        .param("shippingAddress", "120 Nguyen Hue")
                        .param("paymentMethod", "VIETQR"))
                        .andExpect(status().is3xxRedirection())
                        .andReturn();
                createdIds[i] = Integer.valueOf(res.getResponse().getRedirectedUrl().substring("/payment/".length()));
            }
            orderId1 = createdIds[0];
            orderId2 = createdIds[1];
            orderId3 = createdIds[2];

            PaymentTransaction tx1 = paymentTxRepository.findByOrder_OrderId(orderId1).orElseThrow();
            PaymentTransaction tx2 = paymentTxRepository.findByOrder_OrderId(orderId2).orElseThrow();

            ReflectionTestUtils.setField(paymentGatewayService, "vietqrWebhookSecret", "test_sepay_dup_secret");

            // 1. Settle order 1 via SePay webhook -> PAID & publishes payment received email
            mockMvc.perform(post("/api/v1/payments/vietqr-webhook")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Apikey test_sepay_dup_secret")
                    .content("{\"id\":201,\"gateway\":\"MBBank\",\"accountNumber\":\"0349901691\",\"transferType\":\"in\",\"transferAmount\":"
                            + tx1.getAmount() + ",\"referenceCode\":\"FT26348DUP01\",\"content\":\"SIMMEN " + tx1.getTxnRef() + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("PAID"))
                    .andExpect(jsonPath("$.paid").value(true));

            final Integer oid1 = orderId1;
            TransactionalEmailEvent paidEvent1 = applicationEvents.stream(TransactionalEmailEvent.class)
                    .filter(e -> e.subject() != null && e.subject().contains("đã nhận thanh toán đơn hàng #" + oid1))
                    .findFirst()
                    .orElse(null);
            assertNotNull(paidEvent1, "SePay webhook PAID must publish payment-received email event");
            String paidHtml1 = paidEvent1.resolveHtmlBody();
            assertTrue(paidHtml1.contains("#" + oid1));
            assertTrue(paidHtml1.contains("SEPAY-FT26348DUP01"));
            assertTrue(paidHtml1.contains("/account/orders/" + oid1));

            // 2. Reusing same referenceCode on order 2 -> DUPLICATE_GATEWAY_REF & order 2 stays PENDING
            mockMvc.perform(post("/api/v1/payments/vietqr-webhook")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Apikey test_sepay_dup_secret")
                    .content("{\"id\":202,\"gateway\":\"MBBank\",\"accountNumber\":\"0349901691\",\"transferType\":\"in\",\"transferAmount\":"
                            + tx2.getAmount() + ",\"referenceCode\":\"FT26348DUP01\",\"content\":\"SIMMEN " + tx2.getTxnRef() + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.status").value("DUPLICATE_GATEWAY_REF"))
                    .andExpect(jsonPath("$.paid").value(false))
                    .andExpect(jsonPath("$.orderId").value(orderId2));

            assertEquals(Order.PAYMENT_PENDING, orderRepository.findById(orderId2).orElseThrow().getPaymentStatus());
            assertEquals(PaymentTransaction.STATUS_PENDING,
                    paymentTxRepository.findByOrder_OrderId(orderId2).orElseThrow().getStatus());

            // 3. Admin confirms order 2 -> PAID & publishes payment received email
            assertTrue(paymentGatewayService.confirmPaymentByAdmin(orderId2, "admin", "FT_ADMIN_02", "Đối soát thủ công"));
            final Integer oid2 = orderId2;
            TransactionalEmailEvent paidEvent2 = applicationEvents.stream(TransactionalEmailEvent.class)
                    .filter(e -> e.subject() != null && e.subject().contains("đã nhận thanh toán đơn hàng #" + oid2))
                    .findFirst()
                    .orElse(null);
            assertNotNull(paidEvent2, "Admin manual confirm must publish payment-received email event");
            String paidHtml2 = paidEvent2.resolveHtmlBody();
            assertTrue(paidHtml2.contains("#" + oid2));
            assertTrue(paidHtml2.contains("FT_ADMIN_02"));
            assertTrue(paidHtml2.contains("/account/orders/" + oid2));

            // 4. Auto-cancel expired order 3 -> publishes order status updated email
            jdbcTemplate.update("UPDATE dbo.PaymentTransactions SET expiresAt = ? WHERE orderId = ?",
                    LocalDateTime.now().minusMinutes(20), orderId3);
            assertTrue(paymentGatewayService.cancelExpiredUnpaidOrders() >= 1);
            final Integer oid3 = orderId3;
            TransactionalEmailEvent cancelEvent3 = applicationEvents.stream(TransactionalEmailEvent.class)
                    .filter(e -> e.subject() != null && e.subject().contains("Cập nhật đơn hàng #" + oid3))
                    .findFirst()
                    .orElse(null);
            assertNotNull(cancelEvent3, "Auto-cancel expired order must publish order-status email event");
            assertTrue(cancelEvent3.resolveHtmlBody().contains("/account/orders/" + oid3));
        } finally {
            ReflectionTestUtils.setField(paymentGatewayService, "vietqrWebhookSecret", "");
            cleanupOrder(orderId3, 1, stockBefore, variantStockBefore);
            cleanupOrder(orderId2, 1, stockBefore, variantStockBefore);
            cleanupOrder(orderId1, 1, stockBefore, variantStockBefore);
        }
    }
}
