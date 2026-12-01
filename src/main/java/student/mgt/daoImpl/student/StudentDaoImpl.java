
package student.mgt.daoImpl.student;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.student.StudentDao;
import student.mgt.entity.student.Student;
import student.mgt.util.TenantContextHolder;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class StudentDaoImpl implements StudentDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Student save(Student student) {

        Long tenantId = TenantContextHolder.requireTenantId();
        student.setTenantId(tenantId);

        entityManager.persist(student);
        entityManager.flush();

        return student;
    }

    @Override
    public Student update(Student student) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Student existing = entityManager.createQuery(
                "SELECT s FROM Student s " +
                        "WHERE s.id = :id AND s.tenantId = :tenantId",
                Student.class
        )
        .setParameter("id", student.getId())
        .setParameter("tenantId", tenantId)
        .getResultStream()
        .findFirst()
        .orElseThrow(() ->
                new IllegalArgumentException(
                        "Student not found in the active school."
                )
        );

        student.setTenantId(existing.getTenantId());

        Student updated = entityManager.merge(student);
        entityManager.flush();

        return updated;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Student> findById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT s FROM Student s " +
                        "WHERE s.id = :id AND s.tenantId = :tenantId",
                Student.class
        )
        .setParameter("id", id)
        .setParameter("tenantId", tenantId)
        .getResultStream()
        .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Student> findAll() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT s FROM Student s " +
                        "JOIN FETCH s.parent " +
                        "LEFT JOIN FETCH s.bus " +
                        "WHERE s.tenantId = :tenantId " +
                        "ORDER BY s.id DESC",
                Student.class
        )
        .setParameter("tenantId", tenantId)
        .getResultList();
    }

    @Override
    public void deleteById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        List<Student> students = entityManager.createQuery(
                "SELECT s FROM Student s " +
                        "WHERE s.id = :id AND s.tenantId = :tenantId",
                Student.class
        )
        .setParameter("id", id)
        .setParameter("tenantId", tenantId)
        .getResultList();

        if (!students.isEmpty()) {
            entityManager.remove(students.get(0));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByRollNo(String rollNo) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                "SELECT COUNT(s) FROM Student s " +
                        "WHERE LOWER(s.rollNo) = LOWER(:rollNo) " +
                        "AND s.tenantId = :tenantId",
                Long.class
        )
        .setParameter("rollNo", rollNo)
        .setParameter("tenantId", tenantId)
        .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByRollNoAndIdNot(String rollNo, Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                "SELECT COUNT(s) FROM Student s " +
                        "WHERE LOWER(s.rollNo) = LOWER(:rollNo) " +
                        "AND s.id <> :id " +
                        "AND s.tenantId = :tenantId",
                Long.class
        )
        .setParameter("rollNo", rollNo)
        .setParameter("id", id)
        .setParameter("tenantId", tenantId)
        .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Student> findByRollNo(String rollNo) {

        Long tenantId = TenantContextHolder.requireTenantId();

        List<Student> result = entityManager.createQuery(
                "SELECT s FROM Student s " +
                        "WHERE LOWER(s.rollNo) = LOWER(:rollNo) " +
                        "AND s.tenantId = :tenantId",
                Student.class
        )
        .setParameter("rollNo", rollNo)
        .setParameter("tenantId", tenantId)
        .getResultList();

        return result.stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Student> findByClassName(String className) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT s FROM Student s " +
                        "JOIN FETCH s.parent " +
                        "LEFT JOIN FETCH s.bus " +
                        "WHERE LOWER(s.className) = LOWER(:className) " +
                        "AND s.tenantId = :tenantId " +
                        "ORDER BY s.name",
                Student.class
        )
        .setParameter("className", className)
        .setParameter("tenantId", tenantId)
        .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Student> findByName(String name) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT s FROM Student s " +
                        "WHERE LOWER(s.name) LIKE LOWER(:name) " +
                        "AND s.tenantId = :tenantId " +
                        "ORDER BY s.name",
                Student.class
        )
        .setParameter("name", "%" + name.trim() + "%")
        .setParameter("tenantId", tenantId)
        .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Student> findByBusId(Long busId) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT s FROM Student s " +
                        "JOIN FETCH s.parent " +
                        "LEFT JOIN FETCH s.bus " +
                        "WHERE s.bus.id = :busId " +
                        "AND s.tenantId = :tenantId " +
                        "ORDER BY s.name",
                Student.class
        )
        .setParameter("busId", busId)
        .setParameter("tenantId", tenantId)
        .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Student> searchStudents(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT s FROM Student s " +
                        "JOIN FETCH s.parent " +
                        "LEFT JOIN FETCH s.bus " +
                        "WHERE s.tenantId = :tenantId AND (" +
                        "LOWER(s.name) LIKE :keyword " +
                        "OR LOWER(s.rollNo) LIKE :keyword " +
                        "OR LOWER(s.className) LIKE :keyword " +
                        "OR LOWER(s.email) LIKE :keyword) " +
                        "ORDER BY s.id DESC",
                Student.class
        )
        .setParameter("tenantId", tenantId)
        .setParameter("keyword", "%" + keyword.trim().toLowerCase() + "%")
        .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Student> findActiveForNotifications() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT s FROM Student s " +
                        "JOIN FETCH s.parent " +
                        "WHERE s.tenantId = :tenantId " +
                        "AND s.active = true " +
                        "ORDER BY s.className, s.name",
                Student.class
        )
        .setParameter("tenantId", tenantId)
        .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Student> findForNotificationsByIds(List<Long> studentIds) {

        if (studentIds == null || studentIds.isEmpty()) {
            return List.of();
        }

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT s FROM Student s " +
                        "JOIN FETCH s.parent " +
                        "WHERE s.tenantId = :tenantId " +
                        "AND s.active = true " +
                        "AND s.id IN :studentIds " +
                        "ORDER BY s.name",
                Student.class
        )
        .setParameter("tenantId", tenantId)
        .setParameter("studentIds", studentIds)
        .getResultList();
    }
    @Override
    @Transactional(readOnly = true)
    public long count() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT COUNT(s) FROM Student s " +
                        "WHERE s.tenantId = :tenantId",
                Long.class
        )
        .setParameter("tenantId", tenantId)
        .getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public long countActiveStudents() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT COUNT(s) FROM Student s " +
                        "WHERE s.active = true " +
                        "AND s.tenantId = :tenantId",
                Long.class
        )
        .setParameter("tenantId", tenantId)
        .getSingleResult();
    }
}
