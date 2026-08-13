package difabelzone.backend.service.impl;

import difabelzone.backend.entity.AppRole;
import difabelzone.backend.entity.Role;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.RoleRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.UserRoleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserRoleServiceImpl implements UserRoleService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public UserRoleServiceImpl(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional
    public void assignRole(Long userId, String roleName, Long currentAdminId) {
        AppRole targetRole = parseRole(roleName);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));

        if (userId.equals(currentAdminId) && targetRole != AppRole.ROLE_ADMIN) {
            throw new APIException("You cannot change your own role");
        }

        Role role = roleRepository.findByRoleName(targetRole)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "roleName", targetRole.name()));

        user.getRoles().clear();
        user.getRoles().add(role);
        userRepository.save(user);
    }

    private AppRole parseRole(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            throw new APIException("role is required");
        }
        String normalized = roleName.toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring("ROLE_".length());
        }
        return switch (normalized) {
            case "USER" -> AppRole.ROLE_USER;
            case "SELLER" -> AppRole.ROLE_SELLER;
            case "ADMIN" -> AppRole.ROLE_ADMIN;
            default -> throw new APIException("Invalid role: " + roleName + ". Allowed roles: USER, SELLER, ADMIN");
        };
    }
}
