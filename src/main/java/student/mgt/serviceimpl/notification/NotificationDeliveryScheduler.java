package student.mgt.serviceimpl.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import student.mgt.dao.notification.NotificationDeliveryDao;
import student.mgt.dto.notification.NotificationDeliveryTask;

import java.util.List;

@Component
@ConditionalOnProperty(name = "app.notifications.worker.enabled", havingValue = "true", matchIfMissing = false)
public class NotificationDeliveryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationDeliveryScheduler.class);

    private final NotificationDeliveryDao deliveryDao;
    private final NotificationDeliveryWorker worker;
    private final int maxRetries;
    private final int batchSize;

    public NotificationDeliveryScheduler(
            NotificationDeliveryDao deliveryDao,
            NotificationDeliveryWorker worker,
            @Value("${app.notifications.worker.max-retries:3}")
            int maxRetries,
            @Value("${app.notifications.worker.batch-size:50}")
            int batchSize
    ) {
        this.deliveryDao = deliveryDao;
        this.worker = worker;
        this.maxRetries = maxRetries;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString =
            "${app.notifications.worker.poll-delay-ms:5000}")
    public void dispatchPendingDeliveries() {

        try {
            List<NotificationDeliveryTask> tasks =
                    deliveryDao.findPendingTasks(maxRetries, batchSize);

            for (NotificationDeliveryTask task : tasks) {
                worker.process(task);
            }

        } catch (Exception ex) {
            log.error(
                    "Notification queue polling failed: {}",
                    ex.getClass().getSimpleName()
            );
        }
    }
}