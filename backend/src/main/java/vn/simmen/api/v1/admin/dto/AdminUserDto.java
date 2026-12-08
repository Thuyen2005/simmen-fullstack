package vn.simmen.api.v1.admin.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.User;

public record AdminUserDto(
        Integer userId,
        String username,
        String fullName,
        String email,
        String phone,
        int role,
        String roleName,
        boolean active,
        int loyaltyPoints,
        LocalDateTime createdAt) {

    public static AdminUserDto from(User u) {
        int roleVal = u.getRole() != null ? u.getRole() : 0;
        return new AdminUserDto(
                u.getUserId(),
                u.getUsername(),
                u.getFullName(),
                u.getEmail(),
                u.getPhone(),
                roleVal,
                roleVal == 1 ? "ADMIN" : "USER",
                Boolean.TRUE.equals(u.getActive()),
                u.getLoyaltyPoints(),
                u.getCreatedAt());
    }
}
