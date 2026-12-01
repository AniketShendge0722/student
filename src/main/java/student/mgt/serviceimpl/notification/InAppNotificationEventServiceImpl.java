
package student.mgt.serviceimpl.notification;

import java.util.Collection;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import student.mgt.dao.user.UserTenantRoleDao;
import student.mgt.entity.notification.InAppNotification;
import student.mgt.entity.tanant.Tenant;
import student.mgt.entity.user.AppUser;
import student.mgt.service.notification.InAppNotificationEventService;
import student.mgt.util.TenantContextHolder;

@Service
@Transactional
public class InAppNotificationEventServiceImpl
        implements InAppNotificationEventService {

    @PersistenceContext
    private EntityManager entityManager;

    private final UserTenantRoleDao userTenantRoleDao;

    public InAppNotificationEventServiceImpl(
            UserTenantRoleDao userTenantRoleDao) {
        this.userTenantRoleDao = userTenantRoleDao;
    }

    @Override
    public void notifyUser(
            Long recipientUserId,
            String title,
            String message,
            String link,
            String type) {

        if (recipientUserId == null) {
            return;
        }

        notifyUsers(
                List.of(recipientUserId),
                title,
                message,
                link,
                type
        );
    }

    @Override
    public void notifyUsers(
            Collection<Long> recipientUserIds,
            String title,
            String message,
            String link,
            String type) {

        if (recipientUserIds == null || recipientUserIds.isEmpty()) {
            return;
        }

        if (title == null || title.isBlank()
                || message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Notification title and message are required."
            );
        }

        Long tenantId = TenantContextHolder.requireTenantId();

        Tenant tenant = entityManager.getReference(
                Tenant.class, tenantId
        );

        for (Long userId : recipientUserIds) {

            if (userId == null) {
                continue;
            }

            AppUser recipient = entityManager.getReference(
                    AppUser.class, userId
            );

            InAppNotification notification = new InAppNotification();
            notification.setTenant(tenant);
            notification.setRecipient(recipient);
            notification.setTitle(title);
            notification.setMessage(message);
            notification.setLink(link);
            notification.setType(
                    type == null || type.isBlank()
                            ? "INFO"
                            : type
            );
            notification.setRead(false);

            entityManager.persist(notification);
        }
    }

    @Override
    public void notifyEligibleStaff(
            String title,
            String message,
            String link,
            String type) {

        Long tenantId = TenantContextHolder.requireTenantId();

        List<Long> recipientIds =
                userTenantRoleDao
                        .findEligibleStaffUsersByTenantId(tenantId)
                        .stream()
                        .map(AppUser::getId)
                        .toList();

        if (recipientIds.isEmpty()) {
            return;
        }

        notifyUsers(
                recipientIds,
                title,
                message,
                link,
                type
        );
    }
}
