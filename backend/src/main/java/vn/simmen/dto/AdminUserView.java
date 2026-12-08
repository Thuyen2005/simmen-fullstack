package vn.simmen.dto;

import vn.simmen.entity.User;

/**
 * Admin user management view projection excluding sensitive credential hashes.
 */
public record AdminUserView(
        Integer userId,
        String username,
        String fullName,
        String email,
        String phone,
        Integer role,
        Boolean active) {

    public static AdminUserView from(User user) {
        if (user == null) {
            return null;
        }
        return new AdminUserView(
                user.getUserId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getActive());
    }
}
