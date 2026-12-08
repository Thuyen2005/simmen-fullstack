package vn.simmen.api.v1.dto;

import vn.simmen.api.v1.common.PageResponse;

public record NotificationsResponse(
        PageResponse<NotificationDto> page,
        long unreadCount) {
}
