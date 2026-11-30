
package student.mgt.service.permission;

import student.mgt.entity.permission.Permission;
import student.mgt.entity.roll.RolePermission;

import java.util.List;

public interface PermissionService {

    List<Permission> findAll();

    List<RolePermission> findByRoleId(Long roleId);

    List<Permission> findAvailableForRole(Long roleId);

    void assignPermission(Long roleId, Long permissionId);

    void removePermission(Long roleId, Long permissionId);
}
