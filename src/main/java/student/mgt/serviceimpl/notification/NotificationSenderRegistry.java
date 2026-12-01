package student.mgt.serviceimpl.notification;

import org.springframework.stereotype.Component;

import student.mgt.entity.notification.NotificationChannel;
import student.mgt.service.notification.NotificationChannelSender;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class NotificationSenderRegistry {

    private final Map<NotificationChannel, NotificationChannelSender> senders =
            new EnumMap<>(NotificationChannel.class);

    public NotificationSenderRegistry(
            List<NotificationChannelSender> availableSenders
    ) {
        for (NotificationChannelSender sender : availableSenders) {

            NotificationChannel channel = sender.getChannel();

            if (channel == null) {
                throw new IllegalStateException(
                        "A notification sender has no channel."
                );
            }

            if (senders.putIfAbsent(channel, sender) != null) {
                throw new IllegalStateException(
                        "Multiple senders configured for channel: " + channel
                );
            }
        }
    }

    public NotificationChannelSender getSender(NotificationChannel channel) {

        NotificationChannelSender sender = senders.get(channel);

        if (sender == null) {
            throw new IllegalArgumentException(
                    "No sender is configured for channel: " + channel
            );
        }

        return sender;
    }
}