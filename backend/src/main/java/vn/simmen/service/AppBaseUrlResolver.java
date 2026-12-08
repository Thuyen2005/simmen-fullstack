package vn.simmen.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Resolves the canonical public base URL from trusted configuration
 * ({@code simmen.app.base-url}) so Host / X-Forwarded-Host header spoofing
 * cannot poison password-reset links, payment return URLs, or sitemaps.
 */
@Component
public class AppBaseUrlResolver {

    private static final String DEFAULT_BASE_URL = "http://localhost:8080";

    private final String canonicalBaseUrl;

    public AppBaseUrlResolver(@Value("${simmen.app.base-url:" + DEFAULT_BASE_URL + "}") String configuredBaseUrl) {
        this.canonicalBaseUrl = normalize(configuredBaseUrl);
    }

    public String resolve(HttpServletRequest request) {
        if (request == null) {
            return canonicalBaseUrl;
        }
        String ctx = request.getContextPath();
        if (ctx == null || ctx.isBlank() || "/".equals(ctx)) {
            return canonicalBaseUrl;
        }
        String normalizedCtx = ctx.startsWith("/") ? ctx : "/" + ctx;
        if (canonicalBaseUrl.endsWith(normalizedCtx)) {
            return canonicalBaseUrl;
        }
        return canonicalBaseUrl + normalizedCtx;
    }

    static String normalize(String rawUrl) {
        String candidate = (rawUrl == null || rawUrl.isBlank()) ? DEFAULT_BASE_URL : rawUrl.trim();
        while (candidate.endsWith("/")) {
            candidate = candidate.substring(0, candidate.length() - 1);
        }
        if (!candidate.startsWith("http://") && !candidate.startsWith("https://")) {
            return DEFAULT_BASE_URL;
        }
        return candidate;
    }
}
