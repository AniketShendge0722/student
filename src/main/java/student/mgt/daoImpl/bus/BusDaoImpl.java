
package student.mgt.daoImpl.bus;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.bus.BusDao;
import student.mgt.entity.bus.Bus;
import student.mgt.util.TenantContextHolder;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class BusDaoImpl implements BusDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Bus save(Bus bus) {

        Long tenantId = TenantContextHolder.requireTenantId();
        bus.setTenantId(tenantId);

        entityManager.persist(bus);
        entityManager.flush();

        return bus;
    }

    @Override
    public Bus update(Bus bus) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Bus existing = entityManager.createQuery(
                "SELECT b FROM Bus b WHERE b.id = :id AND b.tenantId = :tenantId",
                Bus.class
        )
        .setParameter("id", bus.getId())
        .setParameter("tenantId", tenantId)
        .getResultStream()
        .findFirst()
        .orElseThrow(() ->
                new IllegalArgumentException(
                        "Bus not found in the active school."
                )
        );

        bus.setTenantId(existing.getTenantId());

        Bus updated = entityManager.merge(bus);
        entityManager.flush();

        return updated;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Bus> findById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT b FROM Bus b WHERE b.id = :id AND b.tenantId = :tenantId",
                Bus.class
        )
        .setParameter("id", id)
        .setParameter("tenantId", tenantId)
        .getResultStream()
        .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Bus> findAll() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT b FROM Bus b " +
                        "JOIN FETCH b.route " +
                        "LEFT JOIN FETCH b.students " +
                        "WHERE b.tenantId = :tenantId " +
                        "ORDER BY b.id DESC",
                Bus.class
        )
        .setParameter("tenantId", tenantId)
        .getResultList();
    }

    @Override
    public void deleteById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        List<Bus> buses = entityManager.createQuery(
                "SELECT b FROM Bus b WHERE b.id = :id AND b.tenantId = :tenantId",
                Bus.class
        )
        .setParameter("id", id)
        .setParameter("tenantId", tenantId)
        .getResultList();

        if (!buses.isEmpty()) {
            entityManager.remove(buses.get(0));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Bus> findByBusNumber(String busNumber) {

        Long tenantId = TenantContextHolder.requireTenantId();

        List<Bus> result = entityManager.createQuery(
                "SELECT b FROM Bus b " +
                        "WHERE UPPER(b.busNumber) = UPPER(:busNumber) " +
                        "AND b.tenantId = :tenantId",
                Bus.class
        )
        .setParameter("busNumber", busNumber)
        .setParameter("tenantId", tenantId)
        .getResultList();

        return result.stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByBusNumber(String busNumber) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                "SELECT COUNT(b) FROM Bus b " +
                        "WHERE UPPER(b.busNumber) = UPPER(:busNumber) " +
                        "AND b.tenantId = :tenantId",
                Long.class
        )
        .setParameter("busNumber", busNumber)
        .setParameter("tenantId", tenantId)
        .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByBusNumberAndIdNot(String busNumber, Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                "SELECT COUNT(b) FROM Bus b " +
                        "WHERE UPPER(b.busNumber) = UPPER(:busNumber) " +
                        "AND b.id <> :id " +
                        "AND b.tenantId = :tenantId",
                Long.class
        )
        .setParameter("busNumber", busNumber)
        .setParameter("id", id)
        .setParameter("tenantId", tenantId)
        .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Bus> findByRouteId(Long routeId) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT b FROM Bus b " +
                        "JOIN FETCH b.route " +
                        "LEFT JOIN FETCH b.students " +
                        "WHERE b.route.id = :routeId " +
                        "AND b.tenantId = :tenantId " +
                        "ORDER BY b.busNumber",
                Bus.class
        )
        .setParameter("routeId", routeId)
        .setParameter("tenantId", tenantId)
        .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Bus> searchBuses(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT b FROM Bus b " +
                        "JOIN FETCH b.route " +
                        "LEFT JOIN FETCH b.students " +
                        "WHERE b.tenantId = :tenantId AND (" +
                        "LOWER(b.busNumber) LIKE :keyword " +
                        "OR LOWER(b.driverName) LIKE :keyword " +
                        "OR b.driverPhone LIKE :keyword " +
                        "OR LOWER(b.route.routeName) LIKE :keyword) " +
                        "ORDER BY b.id DESC",
                Bus.class
        )
        .setParameter("tenantId", tenantId)
        .setParameter("keyword", "%" + keyword.trim().toLowerCase() + "%")
        .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT COUNT(b) FROM Bus b WHERE b.tenantId = :tenantId",
                Long.class
        )
        .setParameter("tenantId", tenantId)
        .getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public long countStudentsAssignedToBus(Long busId) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT COUNT(s) FROM Student s " +
                        "WHERE s.bus.id = :busId " +
                        "AND s.tenantId = :tenantId",
                Long.class
        )
        .setParameter("busId", busId)
        .setParameter("tenantId", tenantId)
        .getSingleResult();
    }
}
