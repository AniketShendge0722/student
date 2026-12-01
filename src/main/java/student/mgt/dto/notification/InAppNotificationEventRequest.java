
package student.mgt.dto.notification;

import java.util.Collection;

public record InAppNotificationEventRequest(
        Collection<Long> recipientUserIds,
        String title,
        String message,
        String link,
        String type
) {
}
