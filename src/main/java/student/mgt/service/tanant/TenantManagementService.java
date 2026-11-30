
package student.mgt.service.tanant;

import student.mgt.dto.tanant.TenantForm;
import student.mgt.entity.tanant.Tenant;

import java.util.List;
import java.util.Optional;

public interface TenantManagementService {

    List<Tenant> findAllTenants();

    Optional<Tenant> findTenantById(Long id);

    void createTenant(TenantForm form);

    void updateTenant(Long id, TenantForm form);

    void updateTenantStatus(Long id, boolean active);
}
