package student.mgt.dto.notification;

import student.mgt.entity.notification.NotificationChannel;

public record NotificationDeliveryWorkItem(
        Long tenantId,
        Long deliveryId,
        Long notificationId,
        Integer retryCount,
        NotificationChannel channel,
        String recipientName,
        String recipientEmail,
        String recipientPhone,
        String title,
        String subject,
        String messageBody
) {
}