package student.mgt.service.notification;

import student.mgt.dto.notification.InAppNotificationItem;

import java.util.List;

public interface InAppNotificationService {

    List<InAppNotificationItem> getRecentNotifications(String username);

    long getUnreadCount(String username);

    void markAsRead(Long notificationId, String username);

    void markAsUnread(Long notificationId, String username);

    int markAllAsRead(String username);

    void deleteNotification(Long notificationId, String username);

    Long createNotification(
            Long recipientUserId,
            String title,
            String message,
            String link,
            String type
    );
}
