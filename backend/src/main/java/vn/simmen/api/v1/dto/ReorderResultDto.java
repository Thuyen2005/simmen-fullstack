package vn.simmen.api.v1.dto;

import java.util.List;

public record ReorderResultDto(
        int addedItems,
        int skippedItems,
        int cartCount,
        String message,
        List<String> warnings) {
}
