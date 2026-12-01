package student.mgt.daoImpl.staff;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.staff.StaffContactDao;
import student.mgt.entity.staff.StaffContact;
import student.mgt.entity.tanant.Tenant;
import student.mgt.util.TenantContextHolder;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class StaffContactDaoImpl implements StaffContactDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public StaffContact save(StaffContact staffContact) {

        Long tenantId = TenantContextHolder.requireTenantId();

        // Always assign the active tenant, never trust client-supplied tenant data.
        staffContact.setTenant(
                entityManager.getReference(Tenant.class, tenantId)
        );

        entityManager.persist(staffContact);
        entityManager.flush();

        return staffContact;
    }

    @Override
    public StaffContact update(StaffContact staffContact) {

        StaffContact existing = findById(staffContact.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Staff contact not found in the active school."
                        )
                );

        // Update only editable contact details.
        // Preserve the existing tenant and user associations.
        existing.setFullName(staffContact.getFullName());
        existing.setEmail(staffContact.getEmail());
        existing.setPhone(staffContact.getPhone());
        existing.setDesignation(staffContact.getDesignation());
        existing.setActive(staffContact.isActive());

        entityManager.flush();

        return existing;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StaffContact> findById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT s FROM StaffContact s " +
                                "WHERE s.id = :id " +
                                "AND s.tenant.id = :tenantId",
                        StaffContact.class
                )
                .setParameter("id", id)
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StaffContact> findByUserId(Long userId) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT s FROM StaffContact s " +
                                "WHERE s.user.id = :userId " +
                                "AND s.tenant.id = :tenantId",
                        StaffContact.class
                )
                .setParameter("userId", userId)
                .setParameter("tenantId", tenantId)
                .getResultStream()
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffContact> findAll() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT s FROM StaffContact s " +
                                "WHERE s.tenant.id = :tenantId " +
                                "ORDER BY s.id DESC",
                        StaffContact.class
                )
                .setParameter("tenantId", tenantId)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffContact> findActiveContacts() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT s FROM StaffContact s " +
                                "JOIN FETCH s.user u " +
                                "WHERE s.tenant.id = :tenantId " +
                                "AND s.active = true " +
                                "AND u.enabled = true " +
                                "ORDER BY s.fullName ASC",
                        StaffContact.class
                )
                .setParameter("tenantId", tenantId)
                .getResultList();
    }

    @Override
    public void deleteById(Long id) {

        findById(id).ifPresent(entityManager::remove);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUserId(Long userId) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                        "SELECT COUNT(s) FROM StaffContact s " +
                                "WHERE s.user.id = :userId " +
                                "AND s.tenant.id = :tenantId",
                        Long.class
                )
                .setParameter("userId", userId)
                .setParameter("tenantId", tenantId)
                .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffContact> searchStaffContacts(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }

        Long tenantId = TenantContextHolder.requireTenantId();
        String search = "%" + keyword.trim().toLowerCase() + "%";

        return entityManager.createQuery(
                        "SELECT s FROM StaffContact s " +
                                "WHERE s.tenant.id = :tenantId " +
                                "AND (" +
                                "LOWER(s.fullName) LIKE :keyword " +
                                "OR LOWER(s.email) LIKE :keyword " +
                                "OR s.phone LIKE :keyword " +
                                "OR LOWER(s.designation) LIKE :keyword" +
                                ") " +
                                "ORDER BY s.fullName ASC",
                        StaffContact.class
                )
                .setParameter("tenantId", tenantId)
                .setParameter("keyword", search)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                        "SELECT COUNT(s) FROM StaffContact s " +
                                "WHERE s.tenant.id = :tenantId",
                        Long.class
                )
                .setParameter("tenantId", tenantId)
                .getSingleResult();
    }
}
