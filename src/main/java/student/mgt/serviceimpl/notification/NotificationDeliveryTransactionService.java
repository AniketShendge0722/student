package student.mgt.serviceimpl.notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.notification.NotificationDao;
import student.mgt.dao.notification.NotificationDeliveryDao;
import student.mgt.dto.notification.NotificationDeliveryWorkItem;
import student.mgt.dto.notification.NotificationSendResult;
import student.mgt.entity.notification.NotificationDelivery;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class NotificationDeliveryTransactionService {

    private final NotificationDeliveryDao deliveryDao;
    private final NotificationDao notificationDao;

    public NotificationDeliveryTransactionService(
            NotificationDeliveryDao deliveryDao,
            NotificationDao notificationDao
    ) {
        this.deliveryDao = deliveryDao;
        this.notificationDao = notificationDao;
    }

    @Transactional
    public Optional<NotificationDeliveryWorkItem> claim(
            Long tenantId,
            Long deliveryId,
            int maxRetries
    ) {

        Optional<NotificationDelivery> claimed =
                deliveryDao.claimForProcessing(
                        tenantId,
                        deliveryId,
                        maxRetries
                );

        if (claimed.isEmpty()) {
            return Optional.empty();
        }

        return deliveryDao.findWorkItemForTenant(tenantId, deliveryId);
    }

    @Transactional
    public void complete(
            NotificationDeliveryWorkItem workItem,
            NotificationSendResult result
    ) {

        NotificationDelivery update = new NotificationDelivery();
        update.setId(workItem.deliveryId());
        update.setStatus(result.status());
        update.setProviderMessageId(result.providerMessageId());
        update.setErrorMessage(result.errorMessage());
        update.setRetryCount(workItem.retryCount());

        if (result.status()
                == student.mgt.entity.notification.DeliveryStatus.SENT) {
            update.setSentAt(LocalDateTime.now());
        }

        deliveryDao.updateForTenant(workItem.tenantId(), update);

        notificationDao.refreshProgressForTenant(
                workItem.tenantId(),
                workItem.notificationId()
        );
    }
}