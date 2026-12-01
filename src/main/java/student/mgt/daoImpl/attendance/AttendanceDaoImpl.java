
package student.mgt.daoImpl.attendance;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.attendnce.AttendanceDao;
import student.mgt.entity.attendance.Attendance;
import student.mgt.entity.attendance.AttendanceStatus;
import student.mgt.util.TenantContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class AttendanceDaoImpl implements AttendanceDao {

    @PersistenceContext
    private EntityManager entityManager;

    private Long getTenantId() {
        return TenantContextHolder.requireTenantId();
    }

    @Override
    public Attendance save(Attendance attendance) {

        if (attendance == null || attendance.getStudent() == null
                || attendance.getStudent().getId() == null) {
            throw new IllegalArgumentException(
                    "Attendance student is required."
            );
        }

        Long tenantId = getTenantId();

        Long studentCount = entityManager.createQuery(
                        "SELECT COUNT(s) FROM Student s " +
                                "WHERE s.id = :studentId " +
                                "AND s.tenantId = :tenantId",
                        Long.class
                ).setParameter("studentId", attendance.getStudent().getId())
                .setParameter("tenantId", tenantId)
                .getSingleResult();

        if (studentCount == 0) {
            throw new jakarta.persistence.EntityNotFoundException(
                    "Student not found in the active tenant."
            );
        }

        entityManager.persist(attendance);
        entityManager.flush();

        return attendance;
    }

    @Override
    public Attendance update(Attendance attendance) {

        if (attendance == null || attendance.getId() == null) {
            throw new IllegalArgumentException(
                    "Attendance ID is required."
            );
        }

        Long tenantId = getTenantId();

        Attendance existing = findById(attendance.getId())
                .orElseThrow(() ->
                        new jakarta.persistence.EntityNotFoundException(
                                "Attendance not found in the active tenant."
                        )
                );

        if (attendance.getStudent() == null
                || attendance.getStudent().getId() == null) {
            throw new IllegalArgumentException(
                    "Attendance student is required."
            );
        }

        Long studentCount = entityManager.createQuery(
                        "SELECT COUNT(s) FROM Student s " +
                                "WHERE s.id = :studentId " +
                                "AND s.tenantId = :tenantId",
                        Long.class
                ).setParameter("studentId", attendance.getStudent().getId())
                .setParameter("tenantId", tenantId)
                .getSingleResult();

        if (studentCount == 0) {
            throw new jakarta.persistence.EntityNotFoundException(
                    "Student not found in the active tenant."
            );
        }

        existing.setStudent(attendance.getStudent());
        existing.setDate(attendance.getDate());
        existing.setStatus(attendance.getStatus());
        existing.setRemarks(attendance.getRemarks());

        entityManager.flush();

        return existing;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Attendance> findById(Long id) {

        return entityManager.createQuery(
                        "SELECT a FROM Attendance a " +
                                "JOIN FETCH a.student s " +
                                "WHERE a.id = :id " +
                                "AND s.tenantId = :tenantId",
                        Attendance.class
                ).setParameter("id", id)
                .setParameter("tenantId", getTenantId())
                .getResultStream()
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attendance> findAll() {

        return entityManager.createQuery(
                        "SELECT a FROM Attendance a " +
                                "JOIN FETCH a.student s " +
                                "WHERE s.tenantId = :tenantId " +
                                "ORDER BY a.date DESC, a.id DESC",
                        Attendance.class
                ).setParameter("tenantId", getTenantId())
                .getResultList();
    }

    @Override
    public void deleteById(Long id) {

        Attendance attendance = findById(id).orElse(null);

        if (attendance != null) {
            entityManager.remove(attendance);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attendance> findByDate(LocalDate date) {

        return entityManager.createQuery(
                        "SELECT a FROM Attendance a " +
                                "JOIN FETCH a.student s " +
                                "WHERE a.date = :date " +
                                "AND s.tenantId = :tenantId " +
                                "ORDER BY s.name",
                        Attendance.class
                ).setParameter("date", date)
                .setParameter("tenantId", getTenantId())
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attendance> findByStudentId(Long studentId) {

        return entityManager.createQuery(
                        "SELECT a FROM Attendance a " +
                                "JOIN FETCH a.student s " +
                                "WHERE s.id = :studentId " +
                                "AND s.tenantId = :tenantId " +
                                "ORDER BY a.date DESC",
                        Attendance.class
                ).setParameter("studentId", studentId)
                .setParameter("tenantId", getTenantId())
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attendance> findByStudentIdAndDate(
            Long studentId, LocalDate date) {

        return entityManager.createQuery(
                        "SELECT a FROM Attendance a " +
                                "JOIN FETCH a.student s " +
                                "WHERE s.id = :studentId " +
                                "AND s.tenantId = :tenantId " +
                                "AND a.date = :date",
                        Attendance.class
                ).setParameter("studentId", studentId)
                .setParameter("tenantId", getTenantId())
                .setParameter("date", date)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByStudentIdAndDate(
            Long studentId, LocalDate date) {

        Long count = entityManager.createQuery(
                        "SELECT COUNT(a) FROM Attendance a " +
                                "JOIN a.student s " +
                                "WHERE s.id = :studentId " +
                                "AND s.tenantId = :tenantId " +
                                "AND a.date = :date",
                        Long.class
                ).setParameter("studentId", studentId)
                .setParameter("tenantId", getTenantId())
                .setParameter("date", date)
                .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public long countByDate(LocalDate date) {

        return entityManager.createQuery(
                        "SELECT COUNT(a) FROM Attendance a " +
                                "JOIN a.student s " +
                                "WHERE a.date = :date " +
                                "AND s.tenantId = :tenantId",
                        Long.class
                ).setParameter("date", date)
                .setParameter("tenantId", getTenantId())
                .getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByDateAndStatus(
            LocalDate date, AttendanceStatus status) {

        return entityManager.createQuery(
                        "SELECT COUNT(a) FROM Attendance a " +
                                "JOIN a.student s " +
                                "WHERE a.date = :date " +
                                "AND a.status = :status " +
                                "AND s.tenantId = :tenantId",
                        Long.class
                ).setParameter("date", date)
                .setParameter("status", status)
                .setParameter("tenantId", getTenantId())
                .getSingleResult();
    }
}
