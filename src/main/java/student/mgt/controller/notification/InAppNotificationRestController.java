
package student.mgt.controller.notification;

import java.security.Principal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import student.mgt.dto.notification.InAppNotificationActionResponse;
import student.mgt.dto.notification.InAppNotificationListResponse;
import student.mgt.dto.notification.InAppNotificationUnreadCountResponse;
import student.mgt.service.notification.InAppNotificationService;

@RestController
@RequestMapping("/api/in-app-notifications")
public class InAppNotificationRestController {

    private final InAppNotificationService notificationService;

    public InAppNotificationRestController(
            InAppNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/recent")
    public ResponseEntity<InAppNotificationListResponse> getRecent(
            Principal principal) {

        String username = principal.getName();

        return ResponseEntity.ok(
                new InAppNotificationListResponse(
                        notificationService.getRecentNotifications(username),
                        notificationService.getUnreadCount(username)
                )
        );
    }

    @GetMapping("/unread-count")
    public ResponseEntity<InAppNotificationUnreadCountResponse> getUnreadCount(
            Principal principal) {

        return ResponseEntity.ok(
                new InAppNotificationUnreadCountResponse(
                        notificationService.getUnreadCount(principal.getName())
                )
        );
    }

    @PostMapping("/{notificationId}/read")
    public ResponseEntity<InAppNotificationActionResponse> markAsRead(
            @PathVariable Long notificationId,
            Principal principal) {

        notificationService.markAsRead(
                notificationId,
                principal.getName()
        );

        return ResponseEntity.ok(
                new InAppNotificationActionResponse(
                        true,
                        "Notification marked as read.",
                        1
                )
        );
    }

    @PostMapping("/{notificationId}/unread")
    public ResponseEntity<InAppNotificationActionResponse> markAsUnread(
            @PathVariable Long notificationId,
            Principal principal) {

        notificationService.markAsUnread(
                notificationId,
                principal.getName()
        );

        return ResponseEntity.ok(
                new InAppNotificationActionResponse(
                        true,
                        "Notification marked as unread.",
                        1
                )
        );
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/{notificationId}")
    public ResponseEntity<InAppNotificationActionResponse> deleteNotification(
            @PathVariable Long notificationId,
            Principal principal) {

        notificationService.deleteNotification(
                notificationId,
                principal.getName()
        );

        return ResponseEntity.ok(
                new InAppNotificationActionResponse(
                        true,
                        "Notification deleted.",
                        1
                )
        );
    }

    @PostMapping("/read-all")
    public ResponseEntity<InAppNotificationActionResponse> markAllAsRead(
            Principal principal) {

        int updatedCount = notificationService.markAllAsRead(
                principal.getName()
        );

        return ResponseEntity.ok(
                new InAppNotificationActionResponse(
                        true,
                        "Notifications marked as read.",
                        updatedCount
                )
        );
    }
}
