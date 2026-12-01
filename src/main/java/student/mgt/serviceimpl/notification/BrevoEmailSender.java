package student.mgt.serviceimpl.notification;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import student.mgt.dto.notification.NotificationSendCommand;
import student.mgt.dto.notification.NotificationSendResult;
import student.mgt.entity.notification.NotificationChannel;
import student.mgt.service.notification.NotificationChannelSender;

@Component
public class BrevoEmailSender implements NotificationChannelSender {

    private final JavaMailSender mailSender;
    private final String fromEmail;
    private final String senderName;

    public BrevoEmailSender(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.notifications.email.from:}") String fromEmail,
            @Value("${app.notifications.email.sender-name:SchoolTrack}") String senderName
    ) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.fromEmail = fromEmail;
        this.senderName = senderName;
    }

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public NotificationSendResult send(NotificationSendCommand command) {
        if (mailSender == null) {
            return NotificationSendResult.failed("Email sending is unavailable because SMTP is not configured.");
        }

        if (command.recipientEmail() == null
                || command.recipientEmail().isBlank()) {
            return NotificationSendResult.failed(
                    "Recipient email is missing."
            );
        }

        if (fromEmail == null || fromEmail.isBlank()) {
            return NotificationSendResult.failed(
                    "Email sender address is not configured."
            );
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(mimeMessage, false, "UTF-8");

            helper.setFrom(
                    fromEmail,
                    senderName == null || senderName.isBlank()
                            ? "SchoolTrack"
                            : senderName
            );
            helper.setTo(command.recipientEmail());
            helper.setSubject(
                    command.subject() == null || command.subject().isBlank()
                            ? "SchoolTrack Notification"
                            : command.subject()
            );
            helper.setText(
                    command.messageBody() == null ? "" : command.messageBody(),
                    false
            );

            mailSender.send(mimeMessage);

            // SMTP acceptance does not guarantee inbox delivery.
            return NotificationSendResult.sent(null);

        } catch (MessagingException | java.io.UnsupportedEncodingException ex) {
            return NotificationSendResult.failed(
                    "Email message could not be prepared."
            );

        } catch (MailException ex) {
            // Do not automatically retry an uncertain SMTP outcome.
            return NotificationSendResult.unknown(
                    "Email provider outcome requires review: "
                            + ex.getClass().getSimpleName()
            );
        }
    }
}