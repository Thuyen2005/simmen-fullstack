package vn.simmen.security;

import jakarta.servlet.http.HttpServletRequest;

public final class SecurityPathNormalizer {

    private SecurityPathNormalizer() {
    }

    public static String normalizePath(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        return normalizeUri(request.getRequestURI(), request.getContextPath());
    }

    public static String normalizeUri(String rawUri, String contextPath) {
        if (rawUri == null || rawUri.isEmpty()) {
            return "";
        }
        String normalizedPath = stripMatrixAndCollapseSlashes(rawUri);
        String normalizedCtx = stripMatrixAndCollapseSlashes(contextPath);
        if (!normalizedCtx.isEmpty() && !"/".equals(normalizedCtx)
                && (normalizedPath.equals(normalizedCtx) || normalizedPath.startsWith(normalizedCtx + "/"))) {
            normalizedPath = normalizedPath.substring(normalizedCtx.length());
            if (normalizedPath.isEmpty()) {
                normalizedPath = "/";
            }
        }
        if (normalizedPath.length() > 1 && normalizedPath.endsWith("/")) {
            normalizedPath = normalizedPath.substring(0, normalizedPath.length() - 1);
        }
        return normalizedPath;
    }

    private static String stripMatrixAndCollapseSlashes(String uri) {
        if (uri == null || uri.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(uri.length());
        String[] segments = uri.split("/");
        for (String segment : segments) {
            if (segment.isEmpty()) {
                continue;
            }
            int semiIdx = segment.indexOf(';');
            String cleanSegment = semiIdx >= 0 ? segment.substring(0, semiIdx) : segment;
            if (!cleanSegment.isEmpty()) {
                sb.append('/').append(cleanSegment);
            }
        }
        return sb.length() == 0 ? "/" : sb.toString();
    }
}
