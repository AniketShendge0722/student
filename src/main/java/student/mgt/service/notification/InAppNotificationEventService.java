
package student.mgt.service.notification;

import java.util.Collection;

public interface InAppNotificationEventService {

    void notifyUser(
            Long recipientUserId,
            String title,
            String message,
            String link,
            String type
    );

    void notifyUsers(
            Collection<Long> recipientUserIds,
            String title,
            String message,
            String link,
            String type
    );

    void notifyEligibleStaff(
            String title,
            String message,
            String link,
            String type
    );
}
