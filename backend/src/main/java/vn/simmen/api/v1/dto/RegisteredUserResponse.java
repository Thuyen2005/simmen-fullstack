package vn.simmen.api.v1.dto;

import vn.simmen.entity.User;

public record RegisteredUserResponse(
        Integer userId,
        String username,
        String fullName,
        String email) {

    public static RegisteredUserResponse from(User user) {
        return new RegisteredUserResponse(
                user.getUserId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail());
    }
}
