package student.mgt.dto.notification;

import java.util.List;

public record InAppNotificationResponse(
        long unreadCount,
        List<InAppNotificationItem> notifications
) {}