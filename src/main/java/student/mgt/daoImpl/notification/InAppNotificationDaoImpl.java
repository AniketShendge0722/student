package student.mgt.daoImpl.notification;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.notification.InAppNotificationDao;
import student.mgt.entity.notification.InAppNotification;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class InAppNotificationDaoImpl implements InAppNotificationDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public InAppNotification save(InAppNotification notification) {
        entityManager.persist(notification);
        return notification;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InAppNotification> findRecent(
            Long userId,
            Long tenantId,
            int limit) {

        return entityManager.createQuery(
                        "SELECT n FROM InAppNotification n " +
                                "WHERE n.recipient.id = :userId " +
                                "AND n.tenant.id = :tenantId " +
                                "ORDER BY n.createdAt DESC, n.id DESC",
                        InAppNotification.class
                )
                .setParameter("userId", userId)
                .setParameter("tenantId", tenantId)
                .setMaxResults(Math.max(1, Math.min(limit, 100)))
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(Long userId, Long tenantId) {

        return entityManager.createQuery(
                        "SELECT COUNT(n) FROM InAppNotification n " +
                                "WHERE n.recipient.id = :userId " +
                                "AND n.tenant.id = :tenantId " +
                                "AND n.read = false",
                        Long.class
                )
                .setParameter("userId", userId)
                .setParameter("tenantId", tenantId)
                .getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InAppNotification> findByIdForUser(
            Long notificationId,
            Long userId,
            Long tenantId) {

        return entityManager.createQuery(
                        "SELECT n FROM InAppNotification n " +
                                "WHERE n.id = :notificationId " +
                                "AND n.recipient.id = :userId " +
                                "AND n.tenant.id = :tenantId",
                        InAppNotification.class
                )
                .setParameter("notificationId", notificationId)
                .setParameter("userId", userId)
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst();
    }

    @Override
    public void delete(InAppNotification notification) {
        entityManager.remove(notification);
    }

    @Override
    public int markAllRead(Long userId, Long tenantId) {

        return entityManager.createQuery(
                        "UPDATE InAppNotification n " +
                                "SET n.read = true, n.readAt = :readAt " +
                                "WHERE n.recipient.id = :userId " +
                                "AND n.tenant.id = :tenantId " +
                                "AND n.read = false"
                )
                .setParameter("readAt", LocalDateTime.now())
                .setParameter("userId", userId)
                .setParameter("tenantId", tenantId)
                .executeUpdate();
    }
}