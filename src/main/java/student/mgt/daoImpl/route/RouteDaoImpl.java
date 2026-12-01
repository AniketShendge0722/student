
package student.mgt.daoImpl.route;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.route.RouteDao;
import student.mgt.entity.route.Route;
import student.mgt.util.TenantContextHolder;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class RouteDaoImpl implements RouteDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Route save(Route route) {

        Long tenantId = TenantContextHolder.requireTenantId();
        route.setTenantId(tenantId);

        entityManager.persist(route);
        entityManager.flush();

        return route;
    }

    @Override
    public Route update(Route route) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Route existing = entityManager.createQuery(
                "SELECT r FROM Route r WHERE r.id = :id AND r.tenantId = :tenantId",
                Route.class
        )
        .setParameter("id", route.getId())
        .setParameter("tenantId", tenantId)
        .getResultStream()
        .findFirst()
        .orElseThrow(() ->
                new IllegalArgumentException(
                        "Route not found in the active school."
                )
        );

        route.setTenantId(existing.getTenantId());

        Route updated = entityManager.merge(route);
        entityManager.flush();

        return updated;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Route> findById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT r FROM Route r WHERE r.id = :id AND r.tenantId = :tenantId",
                Route.class
        )
        .setParameter("id", id)
        .setParameter("tenantId", tenantId)
        .getResultStream()
        .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Route> findAll() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT r FROM Route r " +
                        "LEFT JOIN FETCH r.buses " +
                        "WHERE r.tenantId = :tenantId " +
                        "ORDER BY r.id DESC",
                Route.class
        )
        .setParameter("tenantId", tenantId)
        .getResultList();
    }

    @Override
    public void deleteById(Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        List<Route> routes = entityManager.createQuery(
                "SELECT r FROM Route r WHERE r.id = :id AND r.tenantId = :tenantId",
                Route.class
        )
        .setParameter("id", id)
        .setParameter("tenantId", tenantId)
        .getResultList();

        if (!routes.isEmpty()) {
            entityManager.remove(routes.get(0));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Route> searchRoutes(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT DISTINCT r FROM Route r " +
                        "LEFT JOIN FETCH r.buses " +
                        "WHERE r.tenantId = :tenantId AND (" +
                        "LOWER(r.routeName) LIKE :keyword " +
                        "OR LOWER(r.startPoint) LIKE :keyword " +
                        "OR LOWER(r.endPoint) LIKE :keyword " +
                        "OR LOWER(r.stops) LIKE :keyword) " +
                        "ORDER BY r.id DESC",
                Route.class
        )
        .setParameter("tenantId", tenantId)
        .setParameter("keyword", "%" + keyword.trim().toLowerCase() + "%")
        .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByRouteName(String routeName) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                "SELECT COUNT(r) FROM Route r " +
                        "WHERE LOWER(r.routeName) = LOWER(:routeName) " +
                        "AND r.tenantId = :tenantId",
                Long.class
        )
        .setParameter("routeName", routeName)
        .setParameter("tenantId", tenantId)
        .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByRouteNameAndIdNot(String routeName, Long id) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                "SELECT COUNT(r) FROM Route r " +
                        "WHERE LOWER(r.routeName) = LOWER(:routeName) " +
                        "AND r.id <> :id " +
                        "AND r.tenantId = :tenantId",
                Long.class
        )
        .setParameter("routeName", routeName)
        .setParameter("id", id)
        .setParameter("tenantId", tenantId)
        .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasBuses(Long routeId) {

        Long tenantId = TenantContextHolder.requireTenantId();

        Long count = entityManager.createQuery(
                "SELECT COUNT(b) FROM Bus b " +
                        "WHERE b.route.id = :routeId " +
                        "AND b.tenantId = :tenantId",
                Long.class
        )
        .setParameter("routeId", routeId)
        .setParameter("tenantId", tenantId)
        .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return entityManager.createQuery(
                "SELECT COUNT(r) FROM Route r WHERE r.tenantId = :tenantId",
                Long.class
        )
        .setParameter("tenantId", tenantId)
        .getSingleResult();
    }
}
