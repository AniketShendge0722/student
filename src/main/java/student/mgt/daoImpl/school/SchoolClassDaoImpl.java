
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

    Long count;

    if (excludeId == null) {

        count = entityManager.createQuery(
                        "SELECT COUNT(c) FROM SchoolClass c " +
                        "WHERE c.tenantId = :tenantId " +
                        "AND LOWER(c.className) = LOWER(:name)",
                        Long.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .setParameter("name", normalizedName)
                .getSingleResult();

    } else {

        count = entityManager.createQuery(
                        "SELECT COUNT(c) FROM SchoolClass c " +
                        "WHERE c.tenantId = :tenantId " +
                        "AND LOWER(c.className) = LOWER(:name) " +
                        "AND c.id <> :excludeId",
                        Long.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .setParameter("name", normalizedName)
                .setParameter("excludeId", excludeId)
                .getSingleResult();
    }

    return count > 0;
}
       @Override
    public void save(SchoolClass schoolClass) {
        entityManager.persist(schoolClass);
    }

    @Override
    public void update(SchoolClass schoolClass) {
        entityManager.merge(schoolClass);
    }
}
