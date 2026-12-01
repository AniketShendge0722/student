
package student.mgt.daoImpl.parent;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.parent.ParentDao;
import student.mgt.entity.parent.Parent;
import student.mgt.util.TenantContextHolder;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class ParentDaoImpl implements ParentDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Parent save(Parent parent) {

        Long tenantId = TenantContextHolder.requireTenantId();

        // Never trust a tenant ID supplied by the client.
        parent.setTenantId(tenantId);

        entityManager.persist(parent);
        entityManager.flush();

        return parent;
    }

    @Override
    public Parent update(Parent parent) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Parent existingParent = entityManager.createQuery(
                        "SELECT p FROM Parent p " +
                                "WHERE p.id = :id AND p.tenantId = :tenantId",
                        Parent.class
                )
                .setParameter("id", parent.getId())
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Parent not found in the active school."
                        )
                );

        // Keep the existing school association unchanged.
        parent.setTenantId(existingParent.getTenantId());

        Parent updated = entityManager.merge(parent);
        entityManager.flush();

        return updated;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Parent> findById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT p FROM Parent p " +
                                "WHERE p.id = :id AND p.tenantId = :tenantId",
                        Parent.class
                )
                .setParameter("id", id)
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Parent> findAll() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT DISTINCT p FROM Parent p " +
                                "LEFT JOIN FETCH p.students " +
                                "WHERE p.tenantId = :tenantId " +
                                "ORDER BY p.id DESC",
                        Parent.class
                )
                .setParameter("tenantId", tenantId)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Parent> findAllForNotifications() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT p FROM Parent p " +
                                "WHERE p.tenantId = :tenantId " +
                                "ORDER BY p.id ASC",
                        Parent.class
                )
                .setParameter("tenantId", tenantId)
                .getResultList();
    }
    @Override
    public void deleteById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        List<Parent> result = entityManager.createQuery(
                        "SELECT p FROM Parent p " +
                                "WHERE p.id = :id AND p.tenantId = :tenantId",
                        Parent.class
                )
                .setParameter("id", id)
                .setParameter("tenantId", tenantId)
                .getResultList();

        if (!result.isEmpty()) {
            entityManager.remove(result.get(0));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Parent> findByEmail(String email) {

        Long tenantId = TenantContextHolder.requireTenantId();

        List<Parent> result = entityManager.createQuery(
                        "SELECT p FROM Parent p " +
                                "WHERE LOWER(p.email) = LOWER(:email) " +
                                "AND p.tenantId = :tenantId",
                        Parent.class
                )
                .setParameter("email", email)
                .setParameter("tenantId", tenantId)
                .getResultList();

        return result.stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                        "SELECT COUNT(p) FROM Parent p " +
                                "WHERE LOWER(p.email) = LOWER(:email) " +
                                "AND p.tenantId = :tenantId",
                        Long.class
                )
                .setParameter("email", email)
                .setParameter("tenantId", tenantId)
                .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByPhone(String phone) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                        "SELECT COUNT(p) FROM Parent p " +
                                "WHERE p.phone = :phone " +
                                "AND p.tenantId = :tenantId",
                        Long.class
                )
                .setParameter("phone", phone)
                .setParameter("tenantId", tenantId)
                .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByPhoneAndIdNot(String phone, Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                        "SELECT COUNT(p) FROM Parent p " +
                                "WHERE p.phone = :phone " +
                                "AND p.id <> :id " +
                                "AND p.tenantId = :tenantId",
                        Long.class
                )
                .setParameter("phone", phone)
                .setParameter("id", id)
                .setParameter("tenantId", tenantId)
                .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Parent> searchParents(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT DISTINCT p FROM Parent p " +
                                "LEFT JOIN FETCH p.students " +
                                "WHERE p.tenantId = :tenantId " +
                                "AND (" +
                                "LOWER(p.fatherName) LIKE :keyword " +
                                "OR LOWER(p.motherName) LIKE :keyword " +
                                "OR LOWER(p.email) LIKE :keyword " +
                                "OR p.phone LIKE :keyword" +
                                ") " +
                                "ORDER BY p.id DESC",
                        Parent.class
                )
                .setParameter("tenantId", tenantId)
                .setParameter(
                        "keyword",
                        "%" + keyword.trim().toLowerCase() + "%"
                )
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT COUNT(p) FROM Parent p " +
                                "WHERE p.tenantId = :tenantId",
                        Long.class
                )
                .setParameter("tenantId", tenantId)
                .getSingleResult();
    }
}
