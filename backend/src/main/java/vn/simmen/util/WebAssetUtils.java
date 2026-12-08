package vn.simmen.util;

/**
 * Normalizes stored asset paths (local relative paths, root-relative paths, or external CDN/S3 URLs).
 */
public final class WebAssetUtils {

    public static final String DEFAULT_IMAGE_PATH = "images_simmen/default.jpg";

    private WebAssetUtils() {
    }

    public static String resolveAssetSrc(String imagePath) {
        String raw = (imagePath != null && !imagePath.isBlank()) ? imagePath.trim() : DEFAULT_IMAGE_PATH;
        if (isAbsoluteHttpUrl(raw)) {
            return raw;
        }
        return raw.startsWith("/") ? raw : "/" + raw;
    }

    public static String toAbsoluteAssetUrl(String baseUrl, String imagePath) {
        String resolved = resolveAssetSrc(imagePath);
        if (isAbsoluteHttpUrl(resolved)) {
            return resolved;
        }
        String cleanBase = (baseUrl != null) ? baseUrl.trim() : "";
        while (cleanBase.endsWith("/")) {
            cleanBase = cleanBase.substring(0, cleanBase.length() - 1);
        }
        return cleanBase + resolved;
    }

    private static boolean isAbsoluteHttpUrl(String value) {
        String lower = value.toLowerCase(java.util.Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }
}
