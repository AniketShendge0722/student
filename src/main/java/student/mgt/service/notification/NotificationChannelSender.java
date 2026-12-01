package student.mgt.service.notification;

import student.mgt.dto.notification.NotificationSendCommand;
import student.mgt.dto.notification.NotificationSendResult;
import student.mgt.entity.notification.NotificationChannel;

public interface NotificationChannelSender {

    NotificationChannel getChannel();

    NotificationSendResult send(NotificationSendCommand command);
}