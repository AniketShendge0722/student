
package student.mgt.daoImpl.school;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.school.SchoolClassDao;
import student.mgt.entity.school.SchoolClass;
import student.mgt.util.TenantContextHolder;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class SchoolClassDaoImpl implements SchoolClassDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public List<SchoolClass> findAll() {
        return entityManager.createQuery(
                        "SELECT c FROM SchoolClass c " +
                                "WHERE c.tenantId = :tenantId ORDER BY c.id",
                        SchoolClass.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SchoolClass> findAllActive() {
        return entityManager.createQuery(
                        "SELECT c FROM SchoolClass c " +
                                "WHERE c.tenantId = :tenantId AND c.active = true " +
                                "ORDER BY c.id",
                        SchoolClass.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SchoolClass> findById(Long id) {
        List<SchoolClass> result = entityManager.createQuery(
                        "SELECT c FROM SchoolClass c " +
                                "WHERE c.id = :id AND c.tenantId = :tenantId",
                        SchoolClass.class)
                .setParameter("id", id)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .getResultList();

        return result.stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByName(String name, Long excludeId) {
        String normalizedName = name.trim();

        String query = "SELECT COUNT(c) FROM SchoolClass c " +
                "WHERE c.tenantId = :tenantId " +
                "AND LOWER(c.className) = LOWER(:name)";

        if (excludeId != null) {
            query += " AND c.id <> :excludeId";
        }

        var typedQuery = entityManager.createQuery(query, Long.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .setParameter("name", normalizedName);

        if (excludeId != null) {
            typedQuery.setParameter("excludeId", excludeId);
        }

        return typedQuery.getSingleResult() > 0;
    }

    @Override
    public void save(SchoolClass schoolClass) {
        Long tenantId = TenantContextHolder.requireTenantId();

        if (schoolClass.getTenantId() == null ||
                !tenantId.equals(schoolClass.getTenantId())) {
            throw new IllegalArgumentException(
                    "Class tenant does not match the active tenant.");
        }

        entityManager.persist(schoolClass);
    }

    @Override
    public void update(SchoolClass schoolClass) {
        Long tenantId = TenantContextHolder.requireTenantId();

        SchoolClass existing = findById(schoolClass.getId())
                .orElseThrow(() -> new RuntimeException("Class not found."));

        if (!tenantId.equals(schoolClass.getTenantId())) {
            throw new IllegalArgumentException(
                    "Class tenant does not match the active tenant.");
        }

        existing.setClassName(schoolClass.getClassName());
        existing.setActive(schoolClass.isActive());
    }
}
