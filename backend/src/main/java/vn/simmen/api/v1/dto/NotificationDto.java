package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.Notification;

public record NotificationDto(
        Integer notificationId,
        String title,
        String message,
        String type,
        String linkUrl,
        boolean isRead,
        LocalDateTime createdAt) {

    public static NotificationDto from(Notification n) {
        return new NotificationDto(
                n.getNotificationId(),
                n.getTitle(),
                n.getMessage(),
                n.getType(),
                n.getLinkUrl(),
                Boolean.TRUE.equals(n.getIsRead()),
                n.getCreatedAt());
    }
}
