package student.mgt.serviceimpl.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import student.mgt.dto.notification.NotificationDeliveryTask;
import student.mgt.dto.notification.NotificationDeliveryWorkItem;
import student.mgt.dto.notification.NotificationSendCommand;
import student.mgt.dto.notification.NotificationSendResult;
import student.mgt.entity.notification.NotificationChannel;
import student.mgt.service.notification.NotificationChannelSender;

import java.util.Map;
import java.util.Optional;

@Service
public class NotificationDeliveryWorker {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationDeliveryWorker.class);

    private final NotificationDeliveryTransactionService transactionService;
    private final NotificationSenderRegistry senderRegistry;
    private final String smsVariableName;
    private final int maxRetries;

    public NotificationDeliveryWorker(
            NotificationDeliveryTransactionService transactionService,
            NotificationSenderRegistry senderRegistry,
            @Value("${app.notifications.sms.msg91.variable-name:VAR1}")
            String smsVariableName,
            @Value("${app.notifications.worker.max-retries:3}")
            int maxRetries
    ) {
        this.transactionService = transactionService;
        this.senderRegistry = senderRegistry;
        this.smsVariableName = smsVariableName;
        this.maxRetries = maxRetries;
    }

    @Async("notificationTaskExecutor")
    public void process(NotificationDeliveryTask task) {

        if (task == null || task.tenantId() == null
                || task.deliveryId() == null) {
            return;
        }

        Optional<NotificationDeliveryWorkItem> claimed =
                transactionService.claim(
                        task.tenantId(),
                        task.deliveryId(),
                        maxRetries
                );

        if (claimed.isEmpty()) {
            return;
        }

        NotificationDeliveryWorkItem workItem = claimed.get();
        NotificationSendResult result;

        try {
            Map<String, String> smsVariables = Map.of();

            if (workItem.channel() == NotificationChannel.SMS) {

                if (smsVariableName == null || smsVariableName.isBlank()) {
                    result = NotificationSendResult.failed(
                            "MSG91 template variable name is not configured."
                    );
                    transactionService.complete(workItem, result);
                    return;
                }

                if (workItem.messageBody() == null
                        || workItem.messageBody().isBlank()) {
                    result = NotificationSendResult.failed(
                            "SMS message content is empty."
                    );
                    transactionService.complete(workItem, result);
                    return;
                }

                smsVariables = Map.of(
                        smsVariableName,
                        workItem.messageBody()
                );
            }

            NotificationSendCommand command = new NotificationSendCommand(
                    workItem.tenantId(),
                    workItem.deliveryId(),
                    workItem.channel(),
                    workItem.recipientName(),
                    workItem.recipientEmail(),
                    workItem.recipientPhone(),
                    workItem.subject() == null || workItem.subject().isBlank()
                            ? workItem.title()
                            : workItem.subject(),
                    workItem.messageBody(),
                    smsVariables
            );

            NotificationChannelSender sender =
                    senderRegistry.getSender(workItem.channel());

            result = sender.send(command);

            if (result == null) {
                result = NotificationSendResult.unknown(
                        "Notification provider returned no result."
                );
            }

        } catch (Exception ex) {
            log.warn(
                    "Notification processing failed for tenant {} delivery {}: {}",
                    task.tenantId(),
                    task.deliveryId(),
                    ex.getClass().getSimpleName()
            );

            result = NotificationSendResult.unknown(
                    "Notification processing outcome requires review."
            );
        }

        transactionService.complete(workItem, result);
    }
}