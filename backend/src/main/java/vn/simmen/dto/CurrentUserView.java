package vn.simmen.dto;

/**
 * Lightweight projection of the authenticated user exposed to Thymeleaf views without credentials.
 */
public record CurrentUserView(
        Integer userId,
        String username,
        String fullName,
        Integer role) {
}
