package vn.simmen.api.v1.dto;

public record CategoryDto(
        Integer categoryId,
        String categoryName,
        String description,
        long productCount,
        String coverImage) {
}
