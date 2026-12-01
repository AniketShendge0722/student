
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
                                "WHERE s.tenantId = :tenantId " +
                                "ORDER BY s.classId, s.sectionName",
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
                                "AND s.classId = :classId " +
                                "ORDER BY s.sectionName",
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
        String query = "SELECT COUNT(s) FROM Section s " +
                "WHERE s.tenantId = :tenantId " +
                "AND s.classId = :classId " +
                "AND LOWER(s.sectionName) = LOWER(:name)";

        if (excludeId != null) {
            query += " AND s.id <> :excludeId";
        }

        var typedQuery = entityManager.createQuery(query, Long.class)
                .setParameter("tenantId", TenantContextHolder.requireTenantId())
                .setParameter("classId", classId)
                .setParameter("name", name.trim());

        if (excludeId != null) {
            typedQuery.setParameter("excludeId", excludeId);
        }

        return typedQuery.getSingleResult() > 0;
    }

    @Override
    public void save(Section section) {
        Long tenantId = TenantContextHolder.requireTenantId();

        validateSectionTenant(section, tenantId);
        validateClassTenant(section.getClassId(), tenantId);

        entityManager.persist(section);
    }

    @Override
    public void update(Section section) {
        Long tenantId = TenantContextHolder.requireTenantId();

        validateSectionTenant(section, tenantId);
        validateClassTenant(section.getClassId(), tenantId);

        Section existing = findById(section.getId())
                .orElseThrow(() -> new RuntimeException("Section not found."));

        existing.setClassId(section.getClassId());
        existing.setSectionName(section.getSectionName());
        existing.setActive(section.isActive());
    }

    private void validateSectionTenant(Section section, Long tenantId) {
        if (section.getTenantId() == null ||
                !tenantId.equals(section.getTenantId())) {
            throw new IllegalArgumentException(
                    "Section tenant does not match the active tenant.");
        }
    }

    private void validateClassTenant(Long classId, Long tenantId) {
        if (classId == null) {
            return;
        }

        Long count = entityManager.createQuery(
                        "SELECT COUNT(c) FROM SchoolClass c " +
                                "WHERE c.id = :classId " +
                                "AND c.tenantId = :tenantId",
                        Long.class)
                .setParameter("classId", classId)
                .setParameter("tenantId", tenantId)
                .getSingleResult();

        if (count == 0) {
            throw new IllegalArgumentException(
                    "Selected class does not belong to the active tenant.");
        }
    }
}
