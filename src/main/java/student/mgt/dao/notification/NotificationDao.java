package student.mgt.dao.notification;

import student.mgt.entity.notification.Notification;
import student.mgt.entity.notification.NotificationStatus;

import java.util.List;
import java.util.Optional;

public interface NotificationDao {

    Notification save(Notification notification);

    Notification update(Notification notification);

    Notification refreshProgressForTenant(
            Long tenantId,
            Long notificationId
    );

    Optional<Notification> findById(Long id);

    List<Notification> findAll();

    List<Notification> findByStatus(NotificationStatus status);

    List<Notification> findRecent(int limit);

    void deleteById(Long id);

    long count();

    long countByStatus(NotificationStatus status);
}