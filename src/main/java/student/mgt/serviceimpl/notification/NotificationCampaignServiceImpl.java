package student.mgt.serviceimpl.notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.notification.NotificationDao;
import student.mgt.dao.notification.NotificationDeliveryDao;
import student.mgt.dao.user.AppUserDao;

import student.mgt.dto.notification.NotificationCampaignForm;
import student.mgt.dto.notification.NotificationRecipientDto;

import student.mgt.entity.notification.Notification;
import student.mgt.entity.notification.NotificationChannel;
import student.mgt.entity.notification.NotificationDelivery;
import student.mgt.entity.notification.NotificationRecipientType;
import student.mgt.entity.user.AppUser;
import student.mgt.entity.tanant.Tenant;

import student.mgt.service.notification.NotificationCampaignService;
import student.mgt.service.notification.NotificationRecipientService;
import student.mgt.util.TenantContextHolder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional
public class NotificationCampaignServiceImpl
        implements NotificationCampaignService {

    private final NotificationDao notificationDao;
    private final NotificationDeliveryDao deliveryDao;
    private final NotificationRecipientService recipientService;
    private final AppUserDao appUserDao;

    public NotificationCampaignServiceImpl(
            NotificationDao notificationDao,
            NotificationDeliveryDao deliveryDao,
            NotificationRecipientService recipientService,
            AppUserDao appUserDao) {

        this.notificationDao = notificationDao;
        this.deliveryDao = deliveryDao;
        this.recipientService = recipientService;
        this.appUserDao = appUserDao;
    }

    @Override
    public Notification createCampaign(
            NotificationCampaignForm form,
            String username) {

        if (form == null) {
            throw new IllegalArgumentException(
                    "Campaign details are required."
            );
        }

        if (!form.isSendEmail() && !form.isSendSms()) {
            throw new IllegalArgumentException(
                    "Select at least one delivery channel."
            );
        }

        if (form.isSendEmail()
                && (form.getSubject() == null
                || form.getSubject().isBlank())) {
            throw new IllegalArgumentException(
                    "Email subject is required when email is selected."
            );
        }

        if (form.getRecipientType() == null) {
            throw new IllegalArgumentException(
                    "Select a recipient group."
            );
        }

        Long tenantId = TenantContextHolder.requireTenantId();

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Authenticated user is required."
            );
        }

        AppUser creator = appUserDao.findByUsername(username.trim())
                .filter(AppUser::isEnabled)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "The authenticated user could not be found."
                        )
                );

        List<NotificationRecipientDto> recipients;

        if (form.getRecipientType() == NotificationRecipientType.PARENT) {
            recipients = recipientService.findParentRecipientsByStudentIds(
                    form.getStudentIds()
            );
        } else {
            recipients = recipientService.findRecipients(
                    form.getRecipientType()
            );
        }

        if (recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException(
                    "No eligible recipients were found."
            );
        }

        List<NotificationDelivery> deliveries = new ArrayList<>();

        Set<String> emailAddresses = new HashSet<>();
        Set<String> phoneNumbers = new HashSet<>();

        for (NotificationRecipientDto recipient : recipients) {

            if (recipient == null) {
                continue;
            }

            String recipientName = recipient.getRecipientName();

            if (recipientName == null || recipientName.isBlank()) {
                recipientName = "Recipient";
            }

            if (form.isSendEmail()) {

                String email = normalizeEmail(recipient.getEmail());

                if (email != null && emailAddresses.add(email)) {

                    NotificationDelivery delivery =
                            new NotificationDelivery();

                    delivery.setRecipientType(form.getRecipientType());
                    delivery.setRecipientName(recipientName.trim());
                    delivery.setRecipientEmail(email);
                    delivery.setChannel(NotificationChannel.EMAIL);

                    deliveries.add(delivery);
                }
            }

            if (form.isSendSms()) {

                String phone = normalizeIndianPhone(
                        recipient.getPhone()
                );

                if (phone != null && phoneNumbers.add(phone)) {

                    NotificationDelivery delivery =
                            new NotificationDelivery();

                    delivery.setRecipientType(form.getRecipientType());
                    delivery.setRecipientName(recipientName.trim());
                    delivery.setRecipientPhone(phone);
                    delivery.setChannel(NotificationChannel.SMS);

                    deliveries.add(delivery);
                }
            }
        }

        if (deliveries.isEmpty()) {
            throw new IllegalArgumentException(
                    "No recipients have valid contact details for the selected channels."
            );
        }

        Notification notification = new Notification();
        notification.setCreatedBy(creator);
        notification.setTitle(form.getTitle().trim());
        notification.setSubject(
                form.isSendEmail() ? form.getSubject().trim() : null
        );
        notification.setMessageBody(form.getMessageBody().trim());
        notification.setRecipientType(form.getRecipientType());

        notification = notificationDao.save(notification);

        for (NotificationDelivery delivery : deliveries) {
            delivery.setNotification(notification);
        }

        deliveryDao.saveAllForNotification(deliveries);

        return notification;
    }

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            return null;
        }

        String normalized = email.trim().toLowerCase(Locale.ROOT);

        if (normalized.length() > 100
                || !normalized.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            return null;
        }

        return normalized;
    }

    private String normalizeIndianPhone(String phone) {

        if (phone == null || phone.isBlank()) {
            return null;
        }

        String digits = phone.replaceAll("[^0-9]", "");

        if (digits.matches("[6-9][0-9]{9}")) {
            return digits;
        }

        if (digits.matches("91[6-9][0-9]{9}")) {
            return digits;
        }

        return null;
    }
}