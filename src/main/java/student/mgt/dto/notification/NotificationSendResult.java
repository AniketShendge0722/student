package student.mgt.dto.notification;

import student.mgt.entity.notification.DeliveryStatus;

public record NotificationSendResult(
        DeliveryStatus status,
        String providerMessageId,
        String errorMessage
) {
    public NotificationSendResult {
        if (status != DeliveryStatus.SENT
                && status != DeliveryStatus.FAILED
                && status != DeliveryStatus.UNKNOWN) {
            throw new IllegalArgumentException("Invalid final delivery status.");
        }
    }

    public static NotificationSendResult sent(String providerId) {
        return new NotificationSendResult(
                DeliveryStatus.SENT, providerId, null
        );
    }

    public static NotificationSendResult failed(String message) {
        return new NotificationSendResult(
                DeliveryStatus.FAILED, null, safeMessage(message)
        );
    }

    public static NotificationSendResult unknown(String message) {
        return new NotificationSendResult(
                DeliveryStatus.UNKNOWN, null, safeMessage(message)
        );
    }

    private static String safeMessage(String message) {
        if (message == null || message.isBlank()) {
            return "Provider did not return a usable result.";
        }
        return message.length() > 1000 ? message.substring(0, 1000) : message;
    }
}