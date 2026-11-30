
package student.mgt.dao.permission;

import student.mgt.entity.permission.Permission;

import java.util.List;
import java.util.Optional;

public interface PermissionDao {

    List<Permission> findAll();

    List<Permission> findActiveNotAssignedToRole(Long roleId);

    Optional<Permission> findById(Long id);
}
