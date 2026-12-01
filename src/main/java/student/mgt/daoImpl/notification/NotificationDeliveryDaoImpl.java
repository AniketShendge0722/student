package student.mgt.daoImpl.notification;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.notification.NotificationDeliveryDao;
import student.mgt.dto.notification.NotificationDeliveryCounts;
import student.mgt.dto.notification.NotificationDeliveryWorkItem;
import student.mgt.dto.notification.NotificationDeliveryTask;
import student.mgt.entity.notification.DeliveryStatus;
import student.mgt.entity.notification.Notification;
import student.mgt.entity.notification.NotificationChannel;
import student.mgt.entity.notification.NotificationDelivery;
import student.mgt.entity.tanant.Tenant;
import student.mgt.util.TenantContextHolder;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class NotificationDeliveryDaoImpl
        implements NotificationDeliveryDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public NotificationDelivery save(NotificationDelivery delivery) {

        Long tenantId = TenantContextHolder.requireTenantId();

        if (delivery.getNotification() == null
                || delivery.getNotification().getId() == null) {
            throw new IllegalArgumentException(
                    "A valid notification campaign is required."
            );
        }

        Notification notification = entityManager.createQuery(
                        "SELECT n FROM Notification n " +
                                "WHERE n.id = :notificationId " +
                                "AND n.tenant.id = :tenantId",
                        Notification.class
                )
                .setParameter(
                        "notificationId",
                        delivery.getNotification().getId()
                )
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Notification not found in the active school."
                        )
                );

        delivery.setNotification(notification);
        delivery.setTenant(
                entityManager.getReference(Tenant.class, tenantId)
        );

        entityManager.persist(delivery);
        entityManager.flush();

        return delivery;
    }

    @Override
    public List<NotificationDelivery> saveAllForNotification(
            List<NotificationDelivery> deliveries) {

        Long tenantId = TenantContextHolder.requireTenantId();

        if (deliveries == null || deliveries.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one delivery is required."
            );
        }

        Long notificationId = deliveries.get(0).getNotification() == null
                ? null
                : deliveries.get(0).getNotification().getId();

        if (notificationId == null || notificationId <= 0) {
            throw new IllegalArgumentException(
                    "A valid notification campaign is required."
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
                .getResultStream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Notification not found in the active school."
                        )
                );

        Tenant tenant = entityManager.getReference(
                Tenant.class,
                tenantId
        );

        for (NotificationDelivery delivery : deliveries) {

            if (delivery == null
                    || delivery.getNotification() == null
                    || !notificationId.equals(
                            delivery.getNotification().getId()
                    )) {
                throw new IllegalArgumentException(
                        "All deliveries must belong to the same campaign."
                );
            }

            if (delivery.getChannel() == null
                    || delivery.getRecipientType() == null
                    || delivery.getRecipientName() == null
                    || delivery.getRecipientName().isBlank()) {
                throw new IllegalArgumentException(
                        "Delivery recipient details are incomplete."
                );
            }

            if (delivery.getChannel() == NotificationChannel.EMAIL
                    && (delivery.getRecipientEmail() == null
                    || delivery.getRecipientEmail().isBlank())) {
                throw new IllegalArgumentException(
                        "Email delivery requires an email address."
                );
            }

            if (delivery.getChannel() == NotificationChannel.SMS
                    && (delivery.getRecipientPhone() == null
                    || delivery.getRecipientPhone().isBlank())) {
                throw new IllegalArgumentException(
                        "SMS delivery requires a phone number."
                );
            }

            delivery.setNotification(notification);
            delivery.setTenant(tenant);

            entityManager.persist(delivery);
        }

        entityManager.flush();

        return deliveries;
    }
    @Override
    public NotificationDelivery update(NotificationDelivery delivery) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return updateForTenant(tenantId, delivery);
    }

    @Override
    public NotificationDelivery updateForTenant(
            Long tenantId,
            NotificationDelivery delivery) {

        if (tenantId == null || tenantId <= 0) {
            throw new IllegalArgumentException(
                    "A valid tenant ID is required."
            );
        }

        if (delivery == null || delivery.getId() == null) {
            throw new IllegalArgumentException(
                    "Delivery ID is required for update."
            );
        }

        NotificationDelivery existing = entityManager.createQuery(
                        "SELECT d FROM NotificationDelivery d " +
                                "WHERE d.id = :id " +
                                "AND d.tenant.id = :tenantId",
                        NotificationDelivery.class
                )
                .setParameter("id", delivery.getId())
                .setParameter("tenantId", tenantId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Delivery not found in the specified school."
                        )
                );

        existing.setStatus(delivery.getStatus());
        existing.setProviderMessageId(
                delivery.getProviderMessageId()
        );
        existing.setErrorMessage(delivery.getErrorMessage());
        existing.setRetryCount(delivery.getRetryCount());
        existing.setSentAt(delivery.getSentAt());

        entityManager.flush();

        return existing;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findProcessableDeliveryIds(
            Long tenantId,
            int maxRetries,
            int limit) {

        if (tenantId == null || tenantId <= 0) {
            throw new IllegalArgumentException(
                    "A valid tenant ID is required."
            );
        }

        int safeLimit = Math.max(1, Math.min(limit, 500));

        return entityManager.createQuery(
                        "SELECT d.id FROM NotificationDelivery d " +
                                "WHERE d.tenant.id = :tenantId " +
                                "AND (" +
                                "d.status = :pending " +
                                "OR (d.status = :failed " +
                                "AND d.retryCount < :maxRetries)" +
                                ") " +
                                "ORDER BY d.createdAt ASC, d.id ASC",
                        Long.class
                )
                .setParameter("tenantId", tenantId)
                .setParameter("pending", DeliveryStatus.PENDING)
                .setParameter("failed", DeliveryStatus.FAILED)
                .setParameter("maxRetries", Math.max(0, maxRetries))
                .setMaxResults(safeLimit)
                .getResultList();
    }

    @Override
    public Optional<NotificationDelivery> claimForProcessing(
            Long tenantId,
            Long deliveryId,
            int maxRetries) {

        if (tenantId == null || tenantId <= 0
                || deliveryId == null || deliveryId <= 0) {
            throw new IllegalArgumentException(
                    "Valid tenant and delivery IDs are required."
            );
        }

        Optional<NotificationDelivery> lockedDelivery =
                entityManager.createQuery(
                                "SELECT d FROM NotificationDelivery d " +
                                        "WHERE d.id = :deliveryId " +
                                        "AND d.tenant.id = :tenantId",
                                NotificationDelivery.class
                        )
                        .setParameter("deliveryId", deliveryId)
                        .setParameter("tenantId", tenantId)
                        .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                        .getResultStream()
                        .findFirst();

        if (lockedDelivery.isEmpty()) {
            return Optional.empty();
        }

        NotificationDelivery delivery = lockedDelivery.get();

        boolean pending =
                delivery.getStatus() == DeliveryStatus.PENDING;

        boolean retryable =
                delivery.getStatus() == DeliveryStatus.FAILED
                        && maxRetries > 0
                        && delivery.getRetryCount() < maxRetries;

        if (!pending && !retryable) {
            return Optional.empty();
        }

        if (retryable) {
            delivery.setRetryCount(delivery.getRetryCount() + 1);
        }

        delivery.setStatus(DeliveryStatus.PROCESSING);
        delivery.setErrorMessage(null);

        entityManager.flush();

        return Optional.of(delivery);
    }
    @Override
    @Transactional(readOnly = true)
    public List<NotificationDeliveryTask> findPendingTasks(
            int maxRetries,
            int limit) {

        if (maxRetries < 1 || limit < 1 || limit > 500) {
            throw new IllegalArgumentException(
                    "Invalid notification queue limits."
            );
        }

        return entityManager.createQuery(
                        "SELECT new student.mgt.dto.notification.NotificationDeliveryTask(" +
                                "d.tenant.id, d.id) " +
                                "FROM NotificationDelivery d " +
                                "WHERE d.status IN :statuses " +
                                "AND d.retryCount < :maxRetries " +
                                "ORDER BY d.createdAt ASC, d.id ASC",
                        NotificationDeliveryTask.class
                )
                .setParameter(
                        "statuses",
                        List.of(DeliveryStatus.PENDING, DeliveryStatus.FAILED)
                )
                .setParameter("maxRetries", maxRetries)
                .setMaxResults(limit)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NotificationDeliveryWorkItem> findWorkItemForTenant(
            Long tenantId,
            Long deliveryId) {

        if (tenantId == null || tenantId <= 0
                || deliveryId == null || deliveryId <= 0) {
            throw new IllegalArgumentException(
                    "Valid tenant and delivery IDs are required."
            );
        }

        return entityManager.createQuery(
                        "SELECT new student.mgt.dto.notification.NotificationDeliveryWorkItem(" +
                                "d.tenant.id, " +
                                "d.id, " +
                                "n.id, " +
                                "d.retryCount, " +
                                "d.channel, " +
                                "d.recipientName, " +
                                "d.recipientEmail, " +
                                "d.recipientPhone, " +
                                "n.title, " +
                                "n.subject, " +
                                "n.messageBody) " +
                                "FROM NotificationDelivery d " +
                                "JOIN d.notification n " +
                                "WHERE d.id = :deliveryId " +
                                "AND d.tenant.id = :tenantId " +
                                "AND n.tenant.id = :tenantId",
                        NotificationDeliveryWorkItem.class
                )
                .setParameter("deliveryId", deliveryId)
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NotificationDelivery> findById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT d FROM NotificationDelivery d " +
                                "WHERE d.id = :id " +
                                "AND d.tenant.id = :tenantId",
                        NotificationDelivery.class
                )
                .setParameter("id", id)
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationDelivery> findByNotificationId(
            Long notificationId) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT d FROM NotificationDelivery d " +
                                "WHERE d.notification.id = :notificationId " +
                                "AND d.tenant.id = :tenantId " +
                                "ORDER BY d.createdAt DESC",
                        NotificationDelivery.class
                )
                .setParameter("notificationId", notificationId)
                .setParameter("tenantId", tenantId)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationDelivery> findByNotificationIdAndChannel(
            Long notificationId,
            NotificationChannel channel) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT d FROM NotificationDelivery d " +
                                "WHERE d.notification.id = :notificationId " +
                                "AND d.tenant.id = :tenantId " +
                                "AND d.channel = :channel " +
                                "ORDER BY d.createdAt DESC",
                        NotificationDelivery.class
                )
                .setParameter("notificationId", notificationId)
                .setParameter("tenantId", tenantId)
                .setParameter("channel", channel)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationDelivery> findByStatus(
            DeliveryStatus status) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT d FROM NotificationDelivery d " +
                                "WHERE d.tenant.id = :tenantId " +
                                "AND d.status = :status " +
                                "ORDER BY d.createdAt ASC",
                        NotificationDelivery.class
                )
                .setParameter("tenantId", tenantId)
                .setParameter("status", status)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationDelivery> findRetryableDeliveries(
            int maxRetries) {

        Long tenantId = TenantContextHolder.requireTenantId();

        if (maxRetries <= 0) {
            return List.of();
        }

        return entityManager.createQuery(
                        "SELECT d FROM NotificationDelivery d " +
                                "WHERE d.tenant.id = :tenantId " +
                                "AND d.status = :status " +
                                "AND d.retryCount < :maxRetries " +
                                "ORDER BY d.createdAt ASC",
                        NotificationDelivery.class
                )
                .setParameter("tenantId", tenantId)
                .setParameter("status", DeliveryStatus.FAILED)
                .setParameter("maxRetries", maxRetries)
                .getResultList();
    }

    @Override
    public void deleteById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        entityManager.createQuery(
                        "DELETE FROM NotificationDelivery d " +
                                "WHERE d.id = :id " +
                                "AND d.tenant.id = :tenantId"
                )
                .setParameter("id", id)
                .setParameter("tenantId", tenantId)
                .executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationDeliveryCounts findCountsForNotification(
            Long tenantId,
            Long notificationId) {

        if (tenantId == null || tenantId <= 0
                || notificationId == null || notificationId <= 0) {
            throw new IllegalArgumentException(
                    "Valid tenant and notification IDs are required."
            );
        }

        return entityManager.createQuery(
                        "SELECT new student.mgt.dto.notification.NotificationDeliveryCounts(" +
                                "COUNT(d), " +
                                "COUNT(CASE WHEN d.status = :pending THEN d.id ELSE NULL END), " +
                                "COUNT(CASE WHEN d.status = :processing THEN d.id ELSE NULL END), " +
                                "COUNT(CASE WHEN d.status = :sent THEN d.id ELSE NULL END), " +
                                "COUNT(CASE WHEN d.status = :failed THEN d.id ELSE NULL END), " +
                                "COUNT(CASE WHEN d.status = :unknown THEN d.id ELSE NULL END)) " +
                                "FROM NotificationDelivery d " +
                                "WHERE d.tenant.id = :tenantId " +
                                "AND d.notification.id = :notificationId",
                        NotificationDeliveryCounts.class
                )
                .setParameter("tenantId", tenantId)
                .setParameter("notificationId", notificationId)
                .setParameter("pending", DeliveryStatus.PENDING)
                .setParameter("processing", DeliveryStatus.PROCESSING)
                .setParameter("sent", DeliveryStatus.SENT)
                .setParameter("failed", DeliveryStatus.FAILED)
                .setParameter("unknown", DeliveryStatus.UNKNOWN)
                .getSingleResult();
    }
    @Override
    @Transactional(readOnly = true)
    public long countByNotificationId(Long notificationId) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT COUNT(d) FROM NotificationDelivery d " +
                                "WHERE d.notification.id = :notificationId " +
                                "AND d.tenant.id = :tenantId",
                        Long.class
                )
                .setParameter("notificationId", notificationId)
                .setParameter("tenantId", tenantId)
                .getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByNotificationIdAndStatus(
            Long notificationId,
            DeliveryStatus status) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT COUNT(d) FROM NotificationDelivery d " +
                                "WHERE d.notification.id = :notificationId " +
                                "AND d.tenant.id = :tenantId " +
                                "AND d.status = :status",
                        Long.class
                )
                .setParameter("notificationId", notificationId)
                .setParameter("tenantId", tenantId)
                .setParameter("status", status)
                .getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByNotificationIdAndChannel(
            Long notificationId,
            NotificationChannel channel) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT COUNT(d) FROM NotificationDelivery d " +
                                "WHERE d.notification.id = :notificationId " +
                                "AND d.tenant.id = :tenantId " +
                                "AND d.channel = :channel",
                        Long.class
                )
                .setParameter("notificationId", notificationId)
                .setParameter("tenantId", tenantId)
                .setParameter("channel", channel)
                .getSingleResult();
    }
}