package student.mgt.dto.notification;

import student.mgt.entity.notification.NotificationChannel;

import java.util.Map;

public record NotificationSendCommand(
        Long tenantId,
        Long deliveryId,
        NotificationChannel channel,
        String recipientName,
        String recipientEmail,
        String recipientPhone,
        String subject,
        String messageBody,
        Map<String, String> smsVariables
) {
    public NotificationSendCommand {
        if (tenantId == null || tenantId <= 0
                || deliveryId == null || deliveryId <= 0) {
            throw new IllegalArgumentException("Valid tenant and delivery IDs are required.");
        }

        if (channel == null) {
            throw new IllegalArgumentException("Notification channel is required.");
        }

        smsVariables = smsVariables == null ? Map.of() : Map.copyOf(smsVariables);
    }
}