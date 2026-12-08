package vn.simmen.api.v1.dto;

import java.util.Set;

public record AuthMeResponse(
        boolean authenticated,
        AuthUserDto user,
        int cartItemCount,
        long unreadNotificationCount,
        Set<Integer> wishlistProductIds,
        boolean captchaRequired) {
}
