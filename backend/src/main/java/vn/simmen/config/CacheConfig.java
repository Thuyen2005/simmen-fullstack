package vn.simmen.config;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.ConcurrentMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.support.AbstractValueAdaptingCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Configures bounded TTL in-memory caches for read-heavy catalog and public voucher data.
 */
@Configuration
public class CacheConfig {

    public static final String CACHE_CATEGORIES = "categories";
    public static final String CACHE_PUBLIC_VOUCHERS = "publicVouchers";
    public static final String CACHE_HOME_CATALOG = "homeCatalog";
    public static final String CACHE_CATEGORY_COUNTS = "categoryCounts";

    private final List<TtlConcurrentCache> ttlCaches;

    public CacheConfig(@Value("${simmen.cache.ttl-ms:300000}") long ttlMillis) {
        long effectiveTtl = Math.max(1000L, ttlMillis);
        this.ttlCaches = List.of(
                new TtlConcurrentCache(CACHE_CATEGORIES, effectiveTtl),
                new TtlConcurrentCache(CACHE_PUBLIC_VOUCHERS, effectiveTtl),
                new TtlConcurrentCache(CACHE_HOME_CATALOG, effectiveTtl),
                new TtlConcurrentCache(CACHE_CATEGORY_COUNTS, effectiveTtl)
        );
    }

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(ttlCaches);
        return manager;
    }

    @Scheduled(fixedRateString = "${simmen.cache.ttl-ms:300000}")
    public void sweepExpiredCacheEntries() {
        for (TtlConcurrentCache cache : ttlCaches) {
            cache.evictExpiredEntries();
        }
    }

    public static final class TtlConcurrentCache extends AbstractValueAdaptingCache {

        private record TimedEntry(Object storedValue, long expiresAtMillis) {
        }

        private final String name;
        private final long ttlMillis;
        private final ConcurrentMap<Object, TimedEntry> store = new ConcurrentHashMap<>();

        public TtlConcurrentCache(String name, long ttlMillis) {
            super(true);
            this.name = name;
            this.ttlMillis = ttlMillis;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public Object getNativeCache() {
            return store;
        }

        @Override
        protected Object lookup(Object key) {
            TimedEntry entry = store.get(key);
            if (entry == null) {
                return null;
            }
            if (System.currentTimeMillis() > entry.expiresAtMillis()) {
                store.remove(key, entry);
                return null;
            }
            return entry.storedValue();
        }

        @Override
        public void put(Object key, Object value) {
            store.put(key, new TimedEntry(toStoreValue(value), System.currentTimeMillis() + ttlMillis));
        }

        @Override
        public ValueWrapper putIfAbsent(Object key, Object value) {
            long now = System.currentTimeMillis();
            AtomicBoolean inserted = new AtomicBoolean(false);
            TimedEntry existing = store.compute(key, (k, current) -> {
                if (current == null || now > current.expiresAtMillis()) {
                    inserted.set(true);
                    return new TimedEntry(toStoreValue(value), now + ttlMillis);
                }
                inserted.set(false);
                return current;
            });
            return inserted.get() ? null : toValueWrapper(existing.storedValue());
        }

        @Override
        public void evict(Object key) {
            store.remove(key);
        }

        @Override
        public void clear() {
            store.clear();
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T get(Object key, Callable<T> valueLoader) {
            Object existing = lookup(key);
            if (existing != null) {
                return (T) fromStoreValue(existing);
            }
            try {
                T loaded = valueLoader.call();
                put(key, loaded);
                return loaded;
            } catch (RuntimeException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new ValueRetrievalException(key, valueLoader, ex);
            }
        }

        public void evictExpiredEntries() {
            long now = System.currentTimeMillis();
            store.entrySet().removeIf(entry -> now > entry.getValue().expiresAtMillis());
        }
    }
}
