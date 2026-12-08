package vn.simmen.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.simmen.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {

    Page<Notification> findByUser_UserIdOrderByCreatedAtDescNotificationIdDesc(Integer userId, Pageable pageable);

    Page<Notification> findByUser_UserIdAndIsReadFalseOrderByCreatedAtDescNotificationIdDesc(Integer userId, Pageable pageable);

    long countByUser_UserIdAndIsReadFalse(Integer userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.notificationId = :notificationId AND n.user.userId = :userId AND n.isRead = false")
    int markAsReadByOwner(@Param("notificationId") Integer notificationId, @Param("userId") Integer userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.user.userId = :userId AND n.isRead = false")
    int markAllAsReadByOwner(@Param("userId") Integer userId);
}
