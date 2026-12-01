package student.mgt.daoImpl.notification;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.notification.NotificationDao;
import student.mgt.dao.notification.NotificationDeliveryDao;
import student.mgt.dto.notification.NotificationDeliveryCounts;
import student.mgt.entity.notification.Notification;
import student.mgt.entity.notification.NotificationStatus;
import student.mgt.entity.tanant.Tenant;
import student.mgt.util.TenantContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class NotificationDaoImpl implements NotificationDao {

    @PersistenceContext
    private EntityManager entityManager;

    private final NotificationDeliveryDao notificationDeliveryDao;

    public NotificationDaoImpl(
            NotificationDeliveryDao notificationDeliveryDao) {
        this.notificationDeliveryDao = notificationDeliveryDao;
    }

    @Override
    public Notification save(Notification notification) {

        Long tenantId = TenantContextHolder.requireTenantId();

        notification.setTenant(
                entityManager.getReference(Tenant.class, tenantId)
        );

        entityManager.persist(notification);
        entityManager.flush();

        return notification;
    }

    @Override
    public Notification update(Notification notification) {

        Long tenantId = TenantContextHolder.requireTenantId();

        if (notification == null || notification.getId() == null) {
            throw new IllegalArgumentException(
                    "Notification ID is required for update."
            );
        }

        Notification existing = entityManager.createQuery(
                        "SELECT n FROM Notification n " +
                                "WHERE n.id = :id AND n.tenant.id = :tenantId",
                        Notification.class
                )
                .setParameter("id", notification.getId())
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Notification not found in the active school."
                        )
                );

        existing.setTitle(notification.getTitle());
        existing.setSubject(notification.getSubject());
        existing.setMessageBody(notification.getMessageBody());
        existing.setRecipientType(notification.getRecipientType());

        entityManager.flush();

        return existing;
    }

    @Override
    public Notification refreshProgressForTenant(
            Long tenantId,
            Long notificationId) {

        if (tenantId == null || tenantId <= 0
                || notificationId == null || notificationId <= 0) {
            throw new IllegalArgumentException(
                    "Valid tenant and notification IDs are required."
            );
        }

        Notification notification = entityManager.createQuery(
                        "SELECT n FROM Notification n " +
                                "WHERE n.id = :notificationId " +
                                "AND n.tenant.id = :tenantId",
                        Notification.class
                )
                .setParameter("notificationId", notificationId)
                .setParameter("tenantId", tenantId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Notification not found in the specified school."
                        )
                );

        NotificationDeliveryCounts counts =
                notificationDeliveryDao.findCountsForNotification(
                        tenantId,
                        notificationId
                );

        int total = Math.toIntExact(counts.getTotal());
        int pending = Math.toIntExact(counts.getPending());
        int processing = Math.toIntExact(counts.getProcessing());
        int sent = Math.toIntExact(counts.getSent());
        int failed = Math.toIntExact(counts.getFailed());
        int unknown = Math.toIntExact(counts.getUnknown());

        notification.setTotalRecipients(total);
        notification.setSuccessfulDeliveries(sent);
        notification.setFailedDeliveries(failed);
        notification.setUnknownDeliveries(unknown);

        boolean hasActiveDeliveries = pending > 0 || processing > 0;

        if (hasActiveDeliveries) {
            notification.setStatus(
                    processing > 0
                            ? NotificationStatus.PROCESSING
                            : NotificationStatus.PENDING
            );
            notification.setCompletedAt(null);
        } else if (unknown > 0) {
            notification.setStatus(NotificationStatus.REQUIRES_REVIEW);
            setCompletedAtIfMissing(notification);
        } else if (total == 0) {
            notification.setStatus(NotificationStatus.PENDING);
            notification.setCompletedAt(null);
        } else if (sent == total) {
            notification.setStatus(NotificationStatus.COMPLETED);
            setCompletedAtIfMissing(notification);
        } else if (failed == total) {
            notification.setStatus(NotificationStatus.FAILED);
            setCompletedAtIfMissing(notification);
        } else if (sent > 0 && failed > 0) {
            notification.setStatus(NotificationStatus.PARTIALLY_FAILED);
            setCompletedAtIfMissing(notification);
        } else {
            notification.setStatus(NotificationStatus.PENDING);
            notification.setCompletedAt(null);
        }

        entityManager.flush();

        return notification;
    }

    private void setCompletedAtIfMissing(Notification notification) {
        if (notification.getCompletedAt() == null) {
            notification.setCompletedAt(LocalDateTime.now());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> findById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT n FROM Notification n " +
                                "WHERE n.id = :id AND n.tenant.id = :tenantId",
                        Notification.class
                )
                .setParameter("id", id)
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findAll() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT n FROM Notification n " +
                                "WHERE n.tenant.id = :tenantId " +
                                "ORDER BY n.createdAt DESC",
                        Notification.class
                )
                .setParameter("tenantId", tenantId)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findByStatus(NotificationStatus status) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT n FROM Notification n " +
                                "WHERE n.tenant.id = :tenantId " +
                                "AND n.status = :status " +
                                "ORDER BY n.createdAt DESC",
                        Notification.class
                )
                .setParameter("tenantId", tenantId)
                .setParameter("status", status)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findRecent(int limit) {

        Long tenantId = TenantContextHolder.requireTenantId();

        int safeLimit = Math.max(1, Math.min(limit, 100));

        return entityManager.createQuery(
                        "SELECT n FROM Notification n " +
                                "WHERE n.tenant.id = :tenantId " +
                                "ORDER BY n.createdAt DESC",
                        Notification.class
                )
                .setParameter("tenantId", tenantId)
                .setMaxResults(safeLimit)
                .getResultList();
    }

    @Override
    public void deleteById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        entityManager.createQuery(
                        "DELETE FROM Notification n " +
                                "WHERE n.id = :id AND n.tenant.id = :tenantId"
                )
                .setParameter("id", id)
                .setParameter("tenantId", tenantId)
                .executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT COUNT(n) FROM Notification n " +
                                "WHERE n.tenant.id = :tenantId",
                        Long.class
                )
                .setParameter("tenantId", tenantId)
                .getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByStatus(NotificationStatus status) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT COUNT(n) FROM Notification n " +
                                "WHERE n.tenant.id = :tenantId " +
                                "AND n.status = :status",
                        Long.class
                )
                .setParameter("tenantId", tenantId)
                .setParameter("status", status)
                .getSingleResult();
    }
}