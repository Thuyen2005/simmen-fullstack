package vn.simmen.api.v1.dto;

import vn.simmen.entity.User;

public record AuthUserDto(
        Integer userId,
        String username,
        String fullName,
        String email,
        String phone,
        String address,
        Integer role,
        String roleName,
        int loyaltyPoints,
        String loyaltyTier) {

    public static AuthUserDto from(User user) {
        int pts = user.getLoyaltyPoints();
        int role = user.getRole() != null ? user.getRole() : 0;
        return new AuthUserDto(
                user.getUserId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getAddress(),
                role,
                role == 1 ? "ADMIN" : "USER",
                pts,
                resolveTier(pts));
    }

    public static String resolveTier(int points) {
        if (points >= 5000) {
            return "VIP";
        }
        if (points >= 2000) {
            return "Gold";
        }
        if (points >= 500) {
            return "Silver";
        }
        return "Standard";
    }
}
