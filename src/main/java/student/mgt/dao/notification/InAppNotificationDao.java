package student.mgt.dao.notification;

import student.mgt.entity.notification.InAppNotification;

import java.util.List;
import java.util.Optional;

public interface InAppNotificationDao {

    InAppNotification save(InAppNotification notification);

    List<InAppNotification> findRecent(
            Long userId,
            Long tenantId,
            int limit
    );

    long countUnread(Long userId, Long tenantId);

    Optional<InAppNotification> findByIdForUser(
            Long notificationId,
            Long userId,
            Long tenantId
    );

    int markAllRead(Long userId, Long tenantId);

    void delete(InAppNotification notification);
}
