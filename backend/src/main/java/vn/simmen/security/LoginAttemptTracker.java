package vn.simmen.security;

import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpSession;

/**
 * Tracks failed login attempts by (normalizedUsername, clientIp) with a bounded TTL map
 * so clearing or rotating session cookies cannot bypass CAPTCHA enforcement.
 */
@Component
public class LoginAttemptTracker {

    public static final int CAPTCHA_THRESHOLD = 3;
    private static final long WINDOW_MILLIS = 15 * 60 * 1000L;
    private static final int DEFAULT_MAX_ENTRIES = 10_000;

    private static final class AttemptBucket {
        private final long windowStartMillis;
        private final long createdOrder;
        private final AtomicInteger count = new AtomicInteger(0);

        private AttemptBucket(long windowStartMillis, long createdOrder) {
            this.windowStartMillis = windowStartMillis;
            this.createdOrder = createdOrder;
        }
    }

    private final int maxEntries;
    private final AtomicLong sequence = new AtomicLong(0L);
    private final Map<String, AttemptBucket> attempts = new ConcurrentHashMap<>();

    @Autowired
    public LoginAttemptTracker() {
        this(DEFAULT_MAX_ENTRIES);
    }

    public LoginAttemptTracker(int maxEntries) {
        this.maxEntries = Math.max(10, maxEntries);
    }

    public int recordFailure(String username, String clientIp) {
        String key = buildKey(username, clientIp);
        long now = System.currentTimeMillis();
        evictIfNeeded(now);
        AttemptBucket bucket = attempts.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStartMillis >= WINDOW_MILLIS) {
                return new AttemptBucket(now, sequence.incrementAndGet());
            }
            return existing;
        });
        return bucket.count.incrementAndGet();
    }

    public int getFailureCount(String username, String clientIp) {
        String key = buildKey(username, clientIp);
        AttemptBucket bucket = attempts.get(key);
        if (bucket == null) {
            return 0;
        }
        long now = System.currentTimeMillis();
        if (now - bucket.windowStartMillis >= WINDOW_MILLIS) {
            attempts.remove(key, bucket);
            return 0;
        }
        return bucket.count.get();
    }

    public int getEffectiveFailureCount(HttpSession session, String username, String clientIp) {
        int sessionCount = (session != null && session.getAttribute("loginFailCount") instanceof Integer c) ? c : 0;
        return Math.max(sessionCount, getFailureCount(username, clientIp));
    }

    public boolean requiresCaptcha(HttpSession session, String username, String clientIp) {
        return getEffectiveFailureCount(session, username, clientIp) >= CAPTCHA_THRESHOLD;
    }

    public void clearFailures(String username, String clientIp) {
        attempts.remove(buildKey(username, clientIp));
    }

    public void clear() {
        attempts.clear();
    }

    private String buildKey(String username, String clientIp) {
        String normUser = (username != null && !username.isBlank())
                ? username.trim().toLowerCase(Locale.ROOT)
                : "_blank_";
        String normIp = (clientIp != null && !clientIp.isBlank()) ? clientIp.trim() : "unknown";
        return normUser + "|" + normIp;
    }

    private synchronized void evictIfNeeded(long now) {
        if (attempts.size() < maxEntries) {
            return;
        }
        attempts.entrySet().removeIf(e -> now - e.getValue().windowStartMillis >= WINDOW_MILLIS);
        if (attempts.size() >= maxEntries) {
            int toEvict = Math.max(1, (attempts.size() - maxEntries) + Math.max(1, maxEntries / 10));
            attempts.entrySet().stream()
                    .sorted(Comparator
                            .comparingLong((Map.Entry<String, AttemptBucket> e) -> e.getValue().windowStartMillis)
                            .thenComparingLong(e -> e.getValue().createdOrder))
                    .limit(toEvict)
                    .map(Map.Entry::getKey)
                    .toList()
                    .forEach(attempts::remove);
        }
    }
}
