
package student.mgt.daoImpl.section;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import student.mgt.dao.section.SectionDao;
import student.mgt.entity.section.Section;
import student.mgt.util.TenantContextHolder;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class SectionDaoImpl implements SectionDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public List<Section> findAll() {
        return entityManager.createQuery(
                        "SELECT s FROM Section s " +
                                "WHERE s.tenantId = :tenantId ORDER BY s.classId, s.sectionName",
                        Section.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Section> findByClassId(Long classId) {
        return entityManager.createQuery(
                        "SELECT s FROM Section s " +
                                "WHERE s.tenantId = :tenantId " +
                                "AND s.classId = :classId ORDER BY s.sectionName",
                        Section.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .setParameter("classId", classId)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Section> findById(Long id) {
        List<Section> result = entityManager.createQuery(
                        "SELECT s FROM Section s " +
                                "WHERE s.id = :id AND s.tenantId = :tenantId",
                        Section.class)
                .setParameter("id", id)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .getResultList();

        return result.stream().findFirst();
    }

  
@Override
@Transactional(readOnly = true)
public boolean existsByName(Long classId, String name, Long excludeId) {

    String normalizedName = name.trim();

    Long count;

    if (excludeId == null) {

        count = entityManager.createQuery(
                        "SELECT COUNT(s) FROM Section s " +
                        "WHERE s.tenantId = :tenantId " +
                        "AND s.classId = :classId " +
                        "AND LOWER(s.sectionName) = LOWER(:name)",
                        Long.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .setParameter("classId", classId)
                .setParameter("name", normalizedName)
                .getSingleResult();

    } else {

        count = entityManager.createQuery(
                        "SELECT COUNT(s) FROM Section s " +
                        "WHERE s.tenantId = :tenantId " +
                        "AND s.classId = :classId " +
                        "AND LOWER(s.sectionName) = LOWER(:name) " +
                        "AND s.id <> :excludeId",
                        Long.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .setParameter("classId", classId)
                .setParameter("name", normalizedName)
                .setParameter("excludeId", excludeId)
                .getSingleResult();
    }

    return count > 0;
}
    @Override
    public void save(Section section) {
        entityManager.persist(section);
    }

    @Override
    public void update(Section section) {
        entityManager.merge(section);
    }
}
