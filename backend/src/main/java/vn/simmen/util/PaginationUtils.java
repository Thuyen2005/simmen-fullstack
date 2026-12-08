package vn.simmen.util;

import java.util.Locale;
import java.util.function.Function;
import java.util.function.IntFunction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Shared request parameter parsing and 1-based page clamping helpers.
 */
public final class PaginationUtils {

    private PaginationUtils() {
    }

    public static Integer parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Integer parseNonNegativeInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val >= 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Long parseNonNegativeLong(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            long val = Long.parseLong(raw.trim());
            return val >= 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static int parsePage(String raw) {
        if (raw == null || raw.isBlank()) {
            return 1;
        }
        try {
            return Math.max(1, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    public static <T> Page<T> fetchClampedPage(
            int page,
            int pageSize,
            Sort sort,
            Function<Pageable, Page<T>> fetcher) {
        IntFunction<Pageable> factory = sort != null
                ? zeroBased -> PageRequest.of(zeroBased, pageSize, sort)
                : zeroBased -> PageRequest.of(zeroBased, pageSize);
        int safePage = Math.max(1, page);
        Page<T> result = fetcher.apply(factory.apply(safePage - 1));
        if (result.getTotalPages() > 0 && safePage > result.getTotalPages()) {
            result = fetcher.apply(factory.apply(result.getTotalPages() - 1));
        }
        return result;
    }

    public static String clampKeyword(String raw, int maxLength) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    /** Escapes SQL LIKE wildcards ({@code %}, {@code _}, {@code [}) using {@code !} as escape character. */
    public static String escapeLikePattern(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String escaped = trimmed.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_")
                .replace("[", "![");
        return "%" + escaped + "%";
    }
}
