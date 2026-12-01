package student.mgt.dto.notification;

import java.time.LocalDateTime;

public record InAppNotificationItem(
        Long id,
        String title,
        String message,
        String link,
        String type,
        boolean read,
        LocalDateTime createdAt
) {
}