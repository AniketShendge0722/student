package student.mgt.dto.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import student.mgt.entity.notification.NotificationRecipientType;

import java.util.ArrayList;
import java.util.List;

public class NotificationCampaignForm {

    @NotBlank(message = "Campaign title is required.")
    @Size(max = 150, message = "Title cannot exceed 150 characters.")
    private String title;

    @Size(max = 180, message = "Email subject cannot exceed 180 characters.")
    private String subject;

    @NotBlank(message = "Message body is required.")
    @Size(max = 5000, message = "Message cannot exceed 5000 characters.")
    private String messageBody;

    @NotNull(message = "Select the recipient group.")
    private NotificationRecipientType recipientType;

    private List<Long> studentIds = new ArrayList<>();

    private boolean sendEmail;
    private boolean sendSms;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getMessageBody() {
        return messageBody;
    }

    public void setMessageBody(String messageBody) {
        this.messageBody = messageBody;
    }

    public NotificationRecipientType getRecipientType() {
        return recipientType;
    }

    public void setRecipientType(NotificationRecipientType recipientType) {
        this.recipientType = recipientType;
    }

    public List<Long> getStudentIds() {
        return studentIds;
    }

    public void setStudentIds(List<Long> studentIds) {
        this.studentIds = studentIds == null
                ? new ArrayList<>()
                : new ArrayList<>(studentIds);
    }
    public boolean isSendEmail() {
        return sendEmail;
    }

    public void setSendEmail(boolean sendEmail) {
        this.sendEmail = sendEmail;
    }

    public boolean isSendSms() {
        return sendSms;
    }

    public void setSendSms(boolean sendSms) {
        this.sendSms = sendSms;
    }
}