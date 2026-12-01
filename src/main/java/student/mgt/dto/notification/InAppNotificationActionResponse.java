
package student.mgt.dto.notification;

public record InAppNotificationActionResponse(
        boolean success,
        String message,
        int updatedCount
) {
}
