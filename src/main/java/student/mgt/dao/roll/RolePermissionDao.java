
package student.mgt.dao.roll;

import student.mgt.entity.roll.RolePermission;

import java.util.List;

public interface RolePermissionDao {

    List<RolePermission> findByRoleId(Long roleId);

    boolean exists(Long roleId, Long permissionId);

    RolePermission save(RolePermission rolePermission);

    void delete(Long roleId, Long permissionId);
}
