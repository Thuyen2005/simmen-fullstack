package vn.simmen.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RateLimitFilter extends OncePerRequestFilter {

    public static final int DEFAULT_MAX_BUCKET_ENTRIES = 10_000;

    private final boolean enabled;
    private final long windowMillis;
    private final int authMaxRequests;
    private final int apiMaxRequests;
    private final ClientIpResolver clientIpResolver;
    private final int maxBucketEntries;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimitFilter(boolean enabled, long windowSeconds, int authMaxRequests, int apiMaxRequests) {
        this(enabled, windowSeconds, authMaxRequests, apiMaxRequests, false, Set.of(), DEFAULT_MAX_BUCKET_ENTRIES);
    }

    public RateLimitFilter(boolean enabled,
                           long windowSeconds,
                           int authMaxRequests,
                           int apiMaxRequests,
                           boolean trustForwardedFor,
                           Set<String> trustedProxies,
                           int maxBucketEntries) {
        this(enabled, windowSeconds, authMaxRequests, apiMaxRequests,
                new ClientIpResolver(trustForwardedFor, trustedProxies), maxBucketEntries);
    }

    public RateLimitFilter(boolean enabled,
                           long windowSeconds,
                           int authMaxRequests,
                           int apiMaxRequests,
                           ClientIpResolver clientIpResolver,
                           int maxBucketEntries) {
        this.enabled = enabled;
        this.windowMillis = Math.max(1L, windowSeconds) * 1000L;
        this.authMaxRequests = Math.max(1, authMaxRequests);
        this.apiMaxRequests = Math.max(1, apiMaxRequests);
        this.clientIpResolver = clientIpResolver;
        this.maxBucketEntries = Math.max(10, maxBucketEntries);
    }

    private static final class WindowCounter {
        private volatile long windowStartMs;
        private final AtomicInteger count = new AtomicInteger(0);

        private WindowCounter(long windowStartMs) {
            this.windowStartMs = windowStartMs;
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!enabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = resolvePath(request);
        String method = request.getMethod();

        String bucketType = classifyBucket(method, path);
        if (bucketType == null) {
            filterChain.doFilter(request, response);
            return;
        }

        int limit = "AUTH".equals(bucketType) ? authMaxRequests : apiMaxRequests;
        String clientIp = clientIpResolver.extractClientIp(request);
        String key = bucketType + ":" + clientIp;
        long now = System.currentTimeMillis();

        if (!counters.containsKey(key) && counters.size() >= maxBucketEntries) {
            evictIfNeeded(now);
        }

        WindowCounter counter = counters.computeIfAbsent(key, k -> new WindowCounter(now));
        int currentCount;
        synchronized (counter) {
            if (now - counter.windowStartMs >= windowMillis) {
                counter.windowStartMs = now;
                counter.count.set(0);
            }
            currentCount = counter.count.incrementAndGet();
        }

        if (currentCount > limit) {
            long retryAfterSeconds = Math.max(1L, (windowMillis - (now - counter.windowStartMs) + 999L) / 1000L);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            if (path.startsWith("/api/v1/")) {
                response.setContentType("application/problem+json;charset=UTF-8");
                response.getWriter().write(
                        "{\"type\":\"urn:simmen:problem:too_many_requests\",\"title\":\"Too Many Requests\",\"status\":429,\"detail\":\"Quá nhiều yêu cầu, vui lòng thử lại sau "
                                + retryAfterSeconds + " giây.\",\"error\":\"TOO_MANY_REQUESTS\"}");
            } else if ("API".equals(bucketType)) {
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"status\":429,\"message\":\"Quá nhiều yêu cầu, vui lòng thử lại sau.\"}");
            } else {
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().write("Quá nhiều yêu cầu từ địa chỉ IP của bạn. Vui lòng thử lại sau "
                        + retryAfterSeconds + " giây.");
            }
            return;
        }

        filterChain.doFilter(request, response);
    }

    public int getBucketCount() {
        return counters.size();
    }

    public void clearCounters() {
        counters.clear();
    }

    private synchronized void evictIfNeeded(long now) {
        if (counters.size() < maxBucketEntries) {
            return;
        }
        counters.entrySet().removeIf(e -> now - e.getValue().windowStartMs >= windowMillis);
        if (counters.size() < maxBucketEntries) {
            return;
        }
        int toRemove = Math.max(1, (counters.size() - maxBucketEntries) + Math.max(1, maxBucketEntries / 10));
        counters.entrySet().stream()
                .sorted(Comparator.comparingLong(e -> e.getValue().windowStartMs))
                .limit(toRemove)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(counters::remove);
    }

    private String classifyBucket(String method, String path) {
        if (path == null) {
            return null;
        }
        if (path.startsWith("/api/payments/vnpay-ipn")
                || "/api/v1/payments/vietqr-webhook".equals(path)) {
            return null;
        }
        if (("GET".equalsIgnoreCase(method) && "/api/v1/orders/track".equals(path))
                || ("POST".equalsIgnoreCase(method) && (
                        "/login".equals(path)
                        || "/register".equals(path)
                        || "/forgot-password".equals(path)
                        || "/reset-password".equals(path)
                        || "/api/v1/auth/login".equals(path)
                        || "/api/v1/auth/register".equals(path)
                        || "/api/v1/auth/register/send-otp".equals(path)
                        || "/api/v1/auth/forgot-password".equals(path)
                        || "/api/v1/auth/reset-password".equals(path)
                        || "/checkout".equals(path)
                        || "/api/v1/orders".equals(path)
                        || (path.startsWith("/api/v1/orders/") && path.endsWith("/cancel"))
                        || (path.startsWith("/api/v1/payments/") && path.endsWith("/sandbox-confirm"))
                        || "/api/v1/account/password".equals(path)
                        || "/api/v1/account/loyalty/redeem".equals(path)
                        || "/profile/password".equals(path)
                        || "/profile/info".equals(path)
                        || "/profile/loyalty/redeem".equals(path)
                        || (path.startsWith("/orders/") && path.endsWith("/cancel"))
                        || (path.startsWith("/payment/") && path.endsWith("/sandbox-confirm"))
                        || (path.startsWith("/product-detail/") && path.endsWith("/reviews"))
                        || (path.startsWith("/api/v1/products/") && (path.endsWith("/reviews") || path.endsWith("/stock-alerts")))))) {
            return "AUTH";
        }
        if (path.startsWith("/api/")
                || ("POST".equalsIgnoreCase(method) && (
                        path.startsWith("/cart/")
                        || "/wishlist/remove".equals(path)
                        || path.startsWith("/notifications/")))
                || ("GET".equalsIgnoreCase(method) && "/captcha/image".equals(path))) {
            return "API";
        }
        return null;
    }

    private String resolvePath(HttpServletRequest request) {
        return SecurityPathNormalizer.normalizePath(request);
    }
}
