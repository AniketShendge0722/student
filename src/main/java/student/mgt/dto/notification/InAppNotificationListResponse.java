
package student.mgt.dto.notification;

import java.util.List;

public record InAppNotificationListResponse(
        List<InAppNotificationItem> notifications,
        long unreadCount
) {
}
