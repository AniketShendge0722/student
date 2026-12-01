package student.mgt.dto.notification;

import student.mgt.entity.notification.NotificationRecipientType;

public class NotificationRecipientDto {

    private String recipientName;
    private String email;
    private String phone;
    private NotificationRecipientType recipientType;

    public NotificationRecipientDto() {
    }

    public NotificationRecipientDto(
            String recipientName,
            String email,
            String phone,
            NotificationRecipientType recipientType
    ) {
        this.recipientName = recipientName;
        this.email = email;
        this.phone = phone;
        this.recipientType = recipientType;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public NotificationRecipientType getRecipientType() {
        return recipientType;
    }

    public void setRecipientType(NotificationRecipientType recipientType) {
        this.recipientType = recipientType;
    }
}