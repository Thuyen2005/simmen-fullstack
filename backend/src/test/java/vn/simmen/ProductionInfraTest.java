package vn.simmen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;

import vn.simmen.security.RateLimitFilter;
import vn.simmen.service.AppBaseUrlResolver;
import vn.simmen.service.FileStorageService;
import vn.simmen.service.LocalDiskStorageService;
import vn.simmen.service.S3CompatibleStorageService;
import vn.simmen.service.StorageService;

@SpringBootTest
class ProductionInfraTest {

    @Autowired
    private StorageService storageService;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private org.springframework.cache.CacheManager cacheManager;

    @Autowired
    private vn.simmen.service.ProductService productService;

    @Autowired
    private vn.simmen.service.CategoryService categoryService;

    @Autowired
    private vn.simmen.service.VoucherService voucherService;

    @Test
    void localStorageServiceShouldStoreAndDeleteManagedFiles() {
        assertTrue(storageService instanceof LocalDiskStorageService);

        byte[] minimalJpeg = new byte[] {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01
        };
        MockMultipartFile file = new MockMultipartFile("image", "studio.jpg", "image/jpeg", minimalJpeg);
        String storedPath = fileStorageService.storeProductImage(file);

        assertNotNull(storedPath);
        assertTrue(storedPath.startsWith("uploads/"));
        Path diskFile = Paths.get(storedPath).toAbsolutePath();
        assertTrue(Files.exists(diskFile));

        fileStorageService.deleteIfManaged(storedPath);
        assertTrue(Files.notExists(diskFile));
    }

    @Test
    void s3CompatibleStorageShouldSignSigV4AndBuildPublicUrl() {
        S3CompatibleStorageService s3 = new S3CompatibleStorageService(
                "https://account-id.r2.cloudflarestorage.com",
                "auto",
                "simmen-media",
                "AKIAIOSFODNN7EXAMPLE",
                "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY",
                "https://cdn.simmen.vn");

        assertEquals("https://cdn.simmen.vn/products/sp01.jpg", s3.buildPublicUrl("products/sp01.jpg"));

        Map<String, String> headers = s3.signRequest(
                "PUT",
                URI.create("https://account-id.r2.cloudflarestorage.com/simmen-media/products/sp01.jpg"),
                "image/jpeg",
                "test".getBytes(StandardCharsets.UTF_8),
                Instant.parse("2026-12-07T12:00:00Z"));

        assertTrue(headers.containsKey("Authorization"));
        assertTrue(headers.get("Authorization").startsWith("AWS4-HMAC-SHA256 Credential=AKIAIOSFODNN7EXAMPLE/20261207/auto/s3/aws4_request"));
        assertTrue(headers.containsKey("x-amz-content-sha256"));
        assertEquals("20261207T120000Z", headers.get("x-amz-date"));
    }

    @Test
    void rateLimitFilterShouldEnforce429AndRetryAfterWhenThresholdExceeded() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(true, 60, 2, 3);

        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/login");
            req.setRemoteAddr("10.20.30.40");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, new MockFilterChain());
            assertEquals(200, res.getStatus());
        }

        MockHttpServletRequest blockedAuth = new MockHttpServletRequest("POST", "/login");
        blockedAuth.setRemoteAddr("10.20.30.40");
        MockHttpServletResponse blockedAuthRes = new MockHttpServletResponse();
        filter.doFilter(blockedAuth, blockedAuthRes, new MockFilterChain());
        assertEquals(429, blockedAuthRes.getStatus());
        assertNotNull(blockedAuthRes.getHeader("Retry-After"));

        for (int i = 0; i < 3; i++) {
            MockHttpServletRequest apiReq = new MockHttpServletRequest("GET", "/api/products/suggest");
            apiReq.setRemoteAddr("10.20.30.41");
            MockHttpServletResponse apiRes = new MockHttpServletResponse();
            filter.doFilter(apiReq, apiRes, new MockFilterChain());
            assertEquals(200, apiRes.getStatus());
        }

        MockHttpServletRequest blockedApi = new MockHttpServletRequest("GET", "/api/products/suggest");
        blockedApi.setRemoteAddr("10.20.30.41");
        MockHttpServletResponse blockedApiRes = new MockHttpServletResponse();
        filter.doFilter(blockedApi, blockedApiRes, new MockFilterChain());
        assertEquals(429, blockedApiRes.getStatus());
        assertTrue(blockedApiRes.getContentAsString().contains("\"status\":429"));
    }

    @Test
    void rateLimitFilterShouldPreventXffSpoofingCapBucketsAndProtectSensitivePosts() throws Exception {
        // 1. Untrusted remoteAddr cannot spoof X-Forwarded-For to bypass limits
        RateLimitFilter untrustedFilter = new RateLimitFilter(
                true, 60, 2, 5, true, Set.of("172.16.0.0/12"), 20);
        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/checkout");
            req.setRemoteAddr("198.51.100.10");
            req.addHeader("X-Forwarded-For", "203.0.113." + (i + 1));
            MockHttpServletResponse res = new MockHttpServletResponse();
            untrustedFilter.doFilter(req, res, new MockFilterChain());
            assertEquals(200, res.getStatus());
        }
        MockHttpServletRequest spoofAttempt = new MockHttpServletRequest("POST", "/checkout");
        spoofAttempt.setRemoteAddr("198.51.100.10");
        spoofAttempt.addHeader("X-Forwarded-For", "203.0.113.99");
        MockHttpServletResponse spoofRes = new MockHttpServletResponse();
        untrustedFilter.doFilter(spoofAttempt, spoofRes, new MockFilterChain());
        assertEquals(429, spoofRes.getStatus());

        // 2. Trusted proxy picks rightmost untrusted client IP and guards /profile/loyalty/redeem & sandbox-confirm
        RateLimitFilter trustedFilter = new RateLimitFilter(
                true, 60, 1, 5, true, Set.of("172.16.0.0/12"), 20);
        MockHttpServletRequest redeem1 = new MockHttpServletRequest("POST", "/profile/loyalty/redeem");
        redeem1.setRemoteAddr("172.18.0.2");
        redeem1.addHeader("X-Forwarded-For", "1.1.1.1, 198.51.100.77");
        MockHttpServletResponse redeemRes1 = new MockHttpServletResponse();
        trustedFilter.doFilter(redeem1, redeemRes1, new MockFilterChain());
        assertEquals(200, redeemRes1.getStatus());

        MockHttpServletRequest redeem2 = new MockHttpServletRequest("POST", "/payment/5/sandbox-confirm");
        redeem2.setRemoteAddr("172.18.0.2");
        redeem2.addHeader("X-Forwarded-For", "2.2.2.2, 198.51.100.77");
        MockHttpServletResponse redeemRes2 = new MockHttpServletResponse();
        trustedFilter.doFilter(redeem2, redeemRes2, new MockFilterChain());
        assertEquals(429, redeemRes2.getStatus());

        // 3. Bucket map size stays bounded under > maxBuckets distinct IPs in one window
        RateLimitFilter boundedFilter = new RateLimitFilter(true, 60, 5, 5, false, Set.of(), 12);
        for (int i = 0; i < 40; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/login");
            req.setRemoteAddr("192.0.2." + i);
            boundedFilter.doFilter(req, new MockHttpServletResponse(), new MockFilterChain());
        }
        assertTrue(boundedFilter.getBucketCount() <= 12);
    }

    @Test
    void caddyfileAndCiWorkflowShouldExistWithExpectedDirectives() throws Exception {
        Path caddy = Paths.get("deploy/Caddyfile");
        assertTrue(Files.exists(caddy));
        String caddyContent = Files.readString(caddy);
        assertTrue(caddyContent.contains("reverse_proxy simmen-app:8080"));
        assertTrue(caddyContent.contains("Strict-Transport-Security"));

        Path ci = Paths.get(".github/workflows/ci.yml");
        assertTrue(Files.exists(ci));
        String ciContent = Files.readString(ci);
        assertTrue(ciContent.contains("./mvnw -B test"));
        assertTrue(ciContent.contains("docker build"));

        Path prodProps = Paths.get("src/main/resources/application-prod.properties");
        assertTrue(Files.exists(prodProps));
        String prodContent = Files.readString(prodProps);
        assertTrue(prodContent.contains("simmen.payment.sandbox-confirm-enabled=false"));
        assertTrue(prodContent.contains("simmen.payment.vnpay.hash-secret=${VNPAY_HASH_SECRET:}"));
        assertTrue(prodContent.contains("simmen.payment.vnpay.tmn-code=${VNPAY_TMN_CODE:}"));
    }

    @Test
    void appBaseUrlResolverShouldIgnoreSpoofedHostHeadersAndNormalizeConfig() {
        AppBaseUrlResolver resolver = new AppBaseUrlResolver("https://simmen.vn///");
        MockHttpServletRequest spoofed = new MockHttpServletRequest("GET", "/forgot-password");
        spoofed.setScheme("http");
        spoofed.setServerName("evil.attacker.com");
        spoofed.setServerPort(9999);
        spoofed.addHeader("Host", "evil.attacker.com");
        spoofed.addHeader("X-Forwarded-Host", "phish.example.net");

        assertEquals("https://simmen.vn", resolver.resolve(spoofed));

        spoofed.setContextPath("/shop");
        assertEquals("https://simmen.vn/shop", resolver.resolve(spoofed));

        AppBaseUrlResolver invalidSchemeFallback = new AppBaseUrlResolver("javascript:alert(1)");
        assertEquals("http://localhost:8080", invalidSchemeFallback.resolve(null));
    }

    @Test
    void rateLimitFilterShouldHandleMultiHopTrustedProxiesAndMalformedXff() throws Exception {
        RateLimitFilter multiHopFilter = new RateLimitFilter(
                true, 60, 1, 5, true, Set.of("172.16.0.0/12", "10.0.0.0/8"), 20);

        // Rightmost untrusted IP is 198.51.100.77 even across chained internal proxies (10.x, 172.18.x)
        MockHttpServletRequest req1 = new MockHttpServletRequest("POST", "/login");
        req1.setRemoteAddr("172.18.0.2");
        req1.addHeader("X-Forwarded-For", "198.51.100.77, 10.0.0.5, 172.18.0.9");
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        multiHopFilter.doFilter(req1, res1, new MockFilterChain());
        assertEquals(200, res1.getStatus());

        MockHttpServletRequest req2 = new MockHttpServletRequest("POST", "/login");
        req2.setRemoteAddr("10.0.0.8");
        req2.addHeader("X-Forwarded-For", "203.0.113.1, 198.51.100.77, 10.0.0.9");
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        multiHopFilter.doFilter(req2, res2, new MockFilterChain());
        assertEquals(429, res2.getStatus());

        // Malformed or all-trusted XFF falls back safely to remoteAddr
        MockHttpServletRequest malformed = new MockHttpServletRequest("POST", "/login");
        malformed.setRemoteAddr("172.18.0.2");
        malformed.addHeader("X-Forwarded-For", "not-an-ip, 10.0.0.1");
        MockHttpServletResponse malformedRes = new MockHttpServletResponse();
        multiHopFilter.doFilter(malformed, malformedRes, new MockFilterChain());
        assertEquals(200, malformedRes.getStatus());
    }

    @Test
    void rateLimitFilterShouldProtectProfilePasswordInfoAndOrderCancelUnderAuthBucket() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(true, 60, 1, 50);

        for (String path : java.util.List.of("/profile/password", "/profile/info", "/orders/123/cancel")) {
            filter.clearCounters();
            MockHttpServletRequest okReq = new MockHttpServletRequest("POST", path);
            okReq.setRemoteAddr("198.51.100.88");
            MockHttpServletResponse okRes = new MockHttpServletResponse();
            filter.doFilter(okReq, okRes, new MockFilterChain());
            assertEquals(200, okRes.getStatus());

            MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", path);
            blockedReq.setRemoteAddr("198.51.100.88");
            MockHttpServletResponse blockedRes = new MockHttpServletResponse();
            filter.doFilter(blockedReq, blockedRes, new MockFilterChain());
            assertEquals(429, blockedRes.getStatus(), "Expected AUTH rate limit for POST " + path);
        }
    }

    @Test
    void securityConfigShouldIncludeValidS3PublicOriginInCspAndIgnoreInvalidValues() throws Exception {
        vn.simmen.config.SecurityConfig config = new vn.simmen.config.SecurityConfig(null, null);
        org.springframework.test.util.ReflectionTestUtils.setField(config, "s3PublicBaseUrl", "https://cdn.simmen.vn/media/");
        Object validOrigin = org.springframework.test.util.ReflectionTestUtils.invokeMethod(config, "buildExtraImgSrcOrigin");
        assertEquals(" https://cdn.simmen.vn", validOrigin);

        org.springframework.test.util.ReflectionTestUtils.setField(config, "s3PublicBaseUrl", "https://cdn.simmen.vn; script-src 'unsafe-inline'");
        Object injected = org.springframework.test.util.ReflectionTestUtils.invokeMethod(config, "buildExtraImgSrcOrigin");
        assertEquals("", injected);
    }

    @Test
    void s3ConfigGuardAndHotCatalogCachesWithEvictionShouldWork() {
        S3CompatibleStorageService missingS3 = new S3CompatibleStorageService("", "auto", "simmen-media", "", "", "");
        assertThrows(IllegalStateException.class, missingS3::validateConfig);

        S3CompatibleStorageService validS3 = new S3CompatibleStorageService(
                "https://account-id.r2.cloudflarestorage.com", "auto", "simmen-media", "key", "secret", "");
        validS3.validateConfig();

        var homeCache = cacheManager.getCache(vn.simmen.config.CacheConfig.CACHE_HOME_CATALOG);
        var countCache = cacheManager.getCache(vn.simmen.config.CacheConfig.CACHE_CATEGORY_COUNTS);
        assertNotNull(homeCache);
        assertNotNull(countCache);
        homeCache.clear();
        countCache.clear();

        assertTrue(!productService.getNewestProducts().isEmpty());
        assertTrue(!categoryService.getProductCountsByCategory().isEmpty());
        assertNotNull(homeCache.get("newest"));
        assertNotNull(countCache.get("all"));

        try {
            productService.toggleProductActive(1);
            assertNull(homeCache.get("newest"));
            assertNull(countCache.get("all"));
        } finally {
            productService.toggleProductActive(1);
        }
    }

    @Test
    void localDiskStorageShouldRejectPathTraversalAndIgnoreUnmanagedDeletes() throws Exception {
        Path tempRoot = Files.createTempDirectory("simmen-local-storage-test");
        Path uploadRoot = tempRoot.resolve("uploads");
        Path outside = tempRoot.resolve("outside.jpg");
        LocalDiskStorageService local = new LocalDiskStorageService(uploadRoot.toString());

        try {
            assertThrows(IllegalArgumentException.class, () -> local.storeBytes("../evil.jpg", new byte[] { 1 }, "image/jpeg"));
            assertThrows(IllegalArgumentException.class, () -> local.storeBytes("sub/evil.jpg", new byte[] { 1 }, "image/jpeg"));
            assertThrows(IllegalArgumentException.class, () -> local.storeBytes("sub\\evil.jpg", new byte[] { 1 }, "image/jpeg"));
            assertThrows(IllegalArgumentException.class, () -> local.storeBytes("   ", new byte[] { 1 }, "image/jpeg"));

            String stored = local.storeBytes("valid.jpg", new byte[] { 1, 2, 3 }, "image/jpeg");
            assertEquals("uploads/valid.jpg", stored);
            assertTrue(Files.exists(uploadRoot.resolve("valid.jpg")));

            Files.write(outside, new byte[] { 9 });
            local.deleteIfManaged("assets/img/keep.jpg");
            local.deleteIfManaged("uploads/../outside.jpg");
            assertTrue(Files.exists(outside));

            local.deleteIfManaged(stored);
            assertFalse(Files.exists(uploadRoot.resolve("valid.jpg")));
        } finally {
            Files.deleteIfExists(uploadRoot.resolve("valid.jpg"));
            Files.deleteIfExists(outside);
            Files.deleteIfExists(uploadRoot);
            Files.deleteIfExists(tempRoot);
        }
    }

    @Test
    void extendedRateLimitRoutesAndBigDecimalVoucherPercentShouldPreventAbuseAndOverflow() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(true, 60, 50, 1);
        String[][] rateLimitedRoutes = new String[][] {
                { "POST", "/cart/add" },
                { "POST", "/wishlist/remove" },
                { "POST", "/notifications/1/read" },
                { "GET", "/captcha/image" }
        };
        for (int i = 0; i < rateLimitedRoutes.length; i++) {
            String method = rateLimitedRoutes[i][0];
            String path = rateLimitedRoutes[i][1];
            String ip = "198.51.100." + (120 + i);

            MockHttpServletRequest okReq = new MockHttpServletRequest(method, path);
            okReq.setRemoteAddr(ip);
            MockHttpServletResponse okRes = new MockHttpServletResponse();
            filter.doFilter(okReq, okRes, new MockFilterChain());
            assertEquals(200, okRes.getStatus());

            MockHttpServletRequest blockedReq = new MockHttpServletRequest(method, path);
            blockedReq.setRemoteAddr(ip);
            MockHttpServletResponse blockedRes = new MockHttpServletResponse();
            filter.doFilter(blockedReq, blockedRes, new MockFilterChain());
            assertEquals(429, blockedRes.getStatus(), "Expected API rate limit for " + method + " " + path);
        }

        var overflowCheck = voucherService.validateAndCalculate("VIP10", Long.MAX_VALUE);
        assertTrue(overflowCheck.valid());
        assertEquals(150_000L, overflowCheck.discountAmount());
        assertFalse(voucherService.validateAndCalculate("VIP10", -1000L).valid());
    }

    @Test
    void rateLimitShouldGuardReviewsExemptIpnAndCacheTtlShouldExpireCleanly() throws Exception {
        // 1. RateLimitFilter: review POST hits AUTH bucket; VNPay IPN stays exempt
        RateLimitFilter filter = new RateLimitFilter(true, 60, 1, 1);
        String ip = "198.51.100.200";

        MockHttpServletRequest rev1 = new MockHttpServletRequest("POST", "/product-detail/1/reviews");
        rev1.setRemoteAddr(ip);
        MockHttpServletResponse revRes1 = new MockHttpServletResponse();
        filter.doFilter(rev1, revRes1, new MockFilterChain());
        assertEquals(200, revRes1.getStatus());

        MockHttpServletRequest rev2 = new MockHttpServletRequest("POST", "/product-detail/1/reviews");
        rev2.setRemoteAddr(ip);
        MockHttpServletResponse revRes2 = new MockHttpServletResponse();
        filter.doFilter(rev2, revRes2, new MockFilterChain());
        assertEquals(429, revRes2.getStatus());
        assertNotNull(revRes2.getHeader("Retry-After"));

        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest ipnReq = new MockHttpServletRequest("GET", "/api/payments/vnpay-ipn");
            ipnReq.setRemoteAddr(ip);
            MockHttpServletResponse ipnRes = new MockHttpServletResponse();
            filter.doFilter(ipnReq, ipnRes, new MockFilterChain());
            assertEquals(200, ipnRes.getStatus());
        }

        // 2. CacheConfig.TtlConcurrentCache: putIfAbsent, get(loader), ValueRetrievalException, evictExpiredEntries
        var ttlCache = new vn.simmen.config.CacheConfig.TtlConcurrentCache("r4TestCache", 50L);
        assertNull(ttlCache.putIfAbsent("k1", "v1"));
        var existing = ttlCache.putIfAbsent("k1", "v2");
        assertNotNull(existing);
        assertEquals("v1", existing.get());
        var sameRef = ttlCache.putIfAbsent("k1", "v1");
        assertNotNull(sameRef);
        assertEquals("v1", sameRef.get());

        java.util.concurrent.atomic.AtomicInteger loads = new java.util.concurrent.atomic.AtomicInteger();
        assertEquals("loaded", ttlCache.get("k2", () -> {
            loads.incrementAndGet();
            return "loaded";
        }));
        assertEquals("loaded", ttlCache.get("k2", () -> {
            loads.incrementAndGet();
            return "should-not-reload";
        }));
        assertEquals(1, loads.get());

        assertThrows(org.springframework.cache.Cache.ValueRetrievalException.class,
                () -> ttlCache.get("kErr", () -> {
                    throw new java.io.IOException("checked failure");
                }));

        Thread.sleep(80L);
        assertNull(ttlCache.putIfAbsent("k1", "v3"));
        Thread.sleep(80L);
        ttlCache.evictExpiredEntries();
        @SuppressWarnings("unchecked")
        var nativeMap = (java.util.concurrent.ConcurrentMap<Object, ?>) ttlCache.getNativeCache();
        assertTrue(nativeMap.isEmpty());
    }

    @Test
    void paymentGatewayShouldFailFastWhenProdDisablesSandboxWithDefaultOrBlankVnpaySecrets() {
        var txManager = org.mockito.Mockito.mock(org.springframework.transaction.PlatformTransactionManager.class);
        var service = new vn.simmen.service.PaymentGatewayService(null, null, null, null, txManager);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "sandboxConfirmEnabled", false);

        // Default dev secret & tmnCode must be rejected
        org.springframework.test.util.ReflectionTestUtils.setField(service, "vnpayTmnCode", "SIMMEN_SANDBOX");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "vnpayHashSecret", "SIMMEN_DEV_SANDBOX_SECRET_KEY_2026");
        assertThrows(IllegalStateException.class, service::validatePaymentConfiguration);

        // Non-default tmnCode with blank secret must be rejected
        org.springframework.test.util.ReflectionTestUtils.setField(service, "vnpayTmnCode", "PROD_TMN_01");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "vnpayHashSecret", "   ");
        assertThrows(IllegalStateException.class, service::validatePaymentConfiguration);

        // Valid custom secret with default tmnCode must be rejected
        org.springframework.test.util.ReflectionTestUtils.setField(service, "vnpayTmnCode", "SIMMEN_SANDBOX");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "vnpayHashSecret", "StrongProdSecretKey!2026");
        assertThrows(IllegalStateException.class, service::validatePaymentConfiguration);

        // Both non-default passes cleanly
        org.springframework.test.util.ReflectionTestUtils.setField(service, "vnpayTmnCode", "PROD_TMN_01");
        service.validatePaymentConfiguration();
    }

    @Test
    void securityPathNormalizerAndRateLimitShouldBlockMatrixUrlBypass() throws Exception {
        assertEquals("/login", vn.simmen.security.SecurityPathNormalizer.normalizeUri("/login;jsessionid=abc", ""));
        assertEquals("/api/vouchers/validate", vn.simmen.security.SecurityPathNormalizer.normalizeUri("/api;v=1/vouchers;a=b/validate/", ""));
        assertEquals("/orders/5/cancel", vn.simmen.security.SecurityPathNormalizer.normalizeUri("//orders/5;x=1/cancel;y=2", ""));
        assertEquals("/login", vn.simmen.security.SecurityPathNormalizer.normalizeUri("/simmen;a=1/login;jsessionid=123", "/simmen"));

        RateLimitFilter filter = new RateLimitFilter(true, 60, 1, 1);

        MockHttpServletRequest login1 = new MockHttpServletRequest("POST", "/login;jsessionid=1");
        login1.setRemoteAddr("10.30.40.50");
        MockHttpServletResponse loginRes1 = new MockHttpServletResponse();
        filter.doFilter(login1, loginRes1, new MockFilterChain());
        assertEquals(200, loginRes1.getStatus());

        MockHttpServletRequest login2 = new MockHttpServletRequest("POST", "/login;x=2");
        login2.setRemoteAddr("10.30.40.50");
        MockHttpServletResponse loginRes2 = new MockHttpServletResponse();
        filter.doFilter(login2, loginRes2, new MockFilterChain());
        assertEquals(429, loginRes2.getStatus());

        MockHttpServletRequest api1 = new MockHttpServletRequest("GET", "/api;v=1/products/suggest;foo=bar");
        api1.setRemoteAddr("10.30.40.51");
        MockHttpServletResponse apiRes1 = new MockHttpServletResponse();
        filter.doFilter(api1, apiRes1, new MockFilterChain());
        assertEquals(200, apiRes1.getStatus());

        MockHttpServletRequest api2 = new MockHttpServletRequest("GET", "/api/products/suggest");
        api2.setRemoteAddr("10.30.40.51");
        MockHttpServletResponse apiRes2 = new MockHttpServletResponse();
        filter.doFilter(api2, apiRes2, new MockFilterChain());
        assertEquals(429, apiRes2.getStatus());

        MockHttpServletRequest ipn = new MockHttpServletRequest("POST", "/api/payments/vnpay-ipn;x=1");
        ipn.setRemoteAddr("10.30.40.50");
        MockHttpServletResponse ipnRes = new MockHttpServletResponse();
        filter.doFilter(ipn, ipnRes, new MockFilterChain());
        assertEquals(200, ipnRes.getStatus());
    }
}
