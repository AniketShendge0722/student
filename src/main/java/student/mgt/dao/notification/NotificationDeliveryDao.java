package student.mgt.dao.notification;

import student.mgt.dto.notification.NotificationDeliveryCounts;
import student.mgt.dto.notification.NotificationDeliveryWorkItem;
import student.mgt.dto.notification.NotificationDeliveryTask;
import student.mgt.entity.notification.DeliveryStatus;
import student.mgt.entity.notification.NotificationChannel;
import student.mgt.entity.notification.NotificationDelivery;

import java.util.List;
import java.util.Optional;

public interface NotificationDeliveryDao {

    NotificationDelivery save(NotificationDelivery delivery);

    List<NotificationDelivery> saveAllForNotification(
            List<NotificationDelivery> deliveries
    );

    NotificationDelivery update(NotificationDelivery delivery);

    NotificationDelivery updateForTenant(Long tenantId, NotificationDelivery delivery);

    Optional<NotificationDelivery> findById(Long id);

    List<NotificationDelivery> findByNotificationId(Long notificationId);

    List<NotificationDelivery> findByNotificationIdAndChannel(
            Long notificationId,
            NotificationChannel channel
    );

    List<NotificationDelivery> findByStatus(DeliveryStatus status);

    List<NotificationDelivery> findRetryableDeliveries(int maxRetries);

    List<Long> findProcessableDeliveryIds(
            Long tenantId,
            int maxRetries,
            int limit
    );

    Optional<NotificationDelivery> claimForProcessing(
            Long tenantId,
            Long deliveryId,
            int maxRetries
    );

    List<NotificationDeliveryTask> findPendingTasks(
            int maxRetries,
            int limit
    );

    Optional<NotificationDeliveryWorkItem> findWorkItemForTenant(
            Long tenantId,
            Long deliveryId
    );

    NotificationDeliveryCounts findCountsForNotification(
            Long tenantId,
            Long notificationId
    );

    void deleteById(Long id);

    long countByNotificationId(Long notificationId);

    long countByNotificationIdAndStatus(
            Long notificationId,
            DeliveryStatus status
    );

    long countByNotificationIdAndChannel(
            Long notificationId,
            NotificationChannel channel
    );
}