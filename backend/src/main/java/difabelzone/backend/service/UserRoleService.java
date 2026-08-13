package difabelzone.backend.service;

import difabelzone.backend.entity.AppRole;

public interface UserRoleService {

    /**
     * Replaces the roles of the given user with a single role.
     * Only callable from admin-scoped endpoints. An admin cannot change their own role.
     */
    void assignRole(Long userId, String roleName, Long currentAdminId);
}
