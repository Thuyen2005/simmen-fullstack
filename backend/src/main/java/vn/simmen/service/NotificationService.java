package vn.simmen.service;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.entity.Notification;
import vn.simmen.repository.NotificationRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.util.PaginationUtils;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void createNotification(Integer userId, String title, String message, String type, String linkUrl) {
        if (userId == null) {
            return;
        }
        Notification n = new Notification();
        n.setUser(userRepository.getReferenceById(userId));
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type != null ? type : Notification.TYPE_ORDER);
        n.setLinkUrl(linkUrl);
        n.setIsRead(Boolean.FALSE);
        n.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public Page<Notification> getUserNotifications(Integer userId, boolean unreadOnly, int page, int size) {
        if (userId == null) {
            return Page.empty();
        }
        int safeSize = Math.max(1, Math.min(size, 50));
        return PaginationUtils.fetchClampedPage(
                page, safeSize, null,
                pageable -> unreadOnly
                        ? notificationRepository.findByUser_UserIdAndIsReadFalseOrderByCreatedAtDescNotificationIdDesc(userId, pageable)
                        : notificationRepository.findByUser_UserIdOrderByCreatedAtDescNotificationIdDesc(userId, pageable));
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Integer userId) {
        if (userId == null) {
            return 0L;
        }
        return notificationRepository.countByUser_UserIdAndIsReadFalse(userId);
    }

    @Transactional
    public boolean markAsRead(Integer notificationId, Integer userId) {
        if (notificationId == null || userId == null) {
            return false;
        }
        return notificationRepository.markAsReadByOwner(notificationId, userId) > 0;
    }

    @Transactional
    public int markAllAsRead(Integer userId) {
        if (userId == null) {
            return 0;
        }
        return notificationRepository.markAllAsReadByOwner(userId);
    }
}
