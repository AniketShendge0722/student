
package student.mgt.serviceimpl.notification;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.notification.InAppNotificationDao;
import student.mgt.dto.notification.InAppNotificationItem;
import student.mgt.entity.notification.InAppNotification;
import student.mgt.entity.tanant.Tenant;
import student.mgt.entity.user.AppUser;
import student.mgt.service.notification.InAppNotificationService;
import student.mgt.util.TenantContextHolder;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class InAppNotificationServiceImpl
        implements InAppNotificationService {

    private final InAppNotificationDao notificationDao;

    @PersistenceContext
    private EntityManager entityManager;

    public InAppNotificationServiceImpl(
            InAppNotificationDao notificationDao) {
        this.notificationDao = notificationDao;
    }

    private Long currentTenantId() {
        return TenantContextHolder.requireTenantId();
    }

    private AppUser findUser(String username) {
        List<AppUser> users = entityManager.createQuery(
                        "SELECT u FROM AppUser u WHERE LOWER(u.username) = LOWER(:username)",
                        AppUser.class)
                .setParameter("username", username)
                .setMaxResults(1)
                .getResultList();

        if (users.isEmpty()) {
            throw new IllegalStateException("Authenticated user not found.");
        }

        return users.get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InAppNotificationItem> getRecentNotifications(
            String username) {

        AppUser user = findUser(username);

        return notificationDao.findRecent(
                        user.getId(),
                        currentTenantId(),
                        10
                ).stream()
                .map(n -> new InAppNotificationItem(
                        n.getId(),
                        n.getTitle(),
                        n.getMessage(),
                        n.getLink(),
                        n.getType(),
                        n.isRead(),
                        n.getCreatedAt()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount(String username) {
        AppUser user = findUser(username);

        return notificationDao.countUnread(
                user.getId(),
                currentTenantId()
        );
    }

    @Override
    public void markAsRead(Long notificationId, String username) {
        AppUser user = findUser(username);

        InAppNotification notification = notificationDao
                .findByIdForUser(
                        notificationId,
                        user.getId(),
                        currentTenantId()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Notification not found."
                        ));

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
        }
    }

    @Override
    public void markAsUnread(Long notificationId, String username) {
        AppUser user = findUser(username);

        InAppNotification notification = notificationDao.findByIdForUser(
                notificationId,
                user.getId(),
                currentTenantId()
        ).orElseThrow(() ->
                new IllegalArgumentException("Notification not found."));

        notification.setRead(false);
        notification.setReadAt(null);
    }

    @Override
    public void deleteNotification(Long notificationId, String username) {
        AppUser user = findUser(username);

        InAppNotification notification = notificationDao.findByIdForUser(
                notificationId,
                user.getId(),
                currentTenantId()
        ).orElseThrow(() ->
                new IllegalArgumentException("Notification not found."));

        notificationDao.delete(notification);
    }

    @Override
    public int markAllAsRead(String username) {
        AppUser user = findUser(username);

        return notificationDao.markAllRead(
                user.getId(),
                currentTenantId()
        );
    }

    @Override
    public Long createNotification(
            Long recipientUserId,
            String title,
            String message,
            String link,
            String type) {

        if (title == null || title.isBlank()
                || message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Notification title and message are required."
            );
        }

        AppUser recipient = entityManager.getReference(
                AppUser.class, recipientUserId
        );

        Tenant tenant = entityManager.getReference(
                Tenant.class, currentTenantId()
        );

        InAppNotification notification = new InAppNotification();
        notification.setRecipient(recipient);
        notification.setTenant(tenant);
        notification.setTitle(title.trim());
        notification.setMessage(message.trim());
        notification.setLink(
                link == null || link.isBlank() ? null : link.trim()
        );
        notification.setType(
                type == null || type.isBlank()
                        ? "INFO" : type.trim().toUpperCase()
        );
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());

        notificationDao.save(notification);

        return notification.getId();
    }
}
