package difabelzone.backend.service;

import difabelzone.backend.entity.AppRole;
import difabelzone.backend.entity.Role;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.RoleRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.UserRoleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserRoleServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;

    private UserRoleService userRoleService;

    private User user;

    @BeforeEach
    void setUp() {
        userRoleService = new UserRoleServiceImpl(userRepository, roleRepository);

        user = new User("user1", "user1@example.com", "encoded");
        user.setUserId(2L);
        user.setRoles(new HashSet<>());
    }

    @Test
    void assignRole_success_setsRequestedRole() {
        Role sellerRole = new Role(AppRole.ROLE_SELLER);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(roleRepository.findByRoleName(AppRole.ROLE_SELLER)).thenReturn(Optional.of(sellerRole));

        userRoleService.assignRole(2L, "seller", 1L);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(1)).save(captor.capture());
        assertThat(captor.getValue().getRoles()).containsExactly(sellerRole);
    }

    @Test
    void assignRole_success_acceptsRolePrefix() {
        Role adminRole = new Role(AppRole.ROLE_ADMIN);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(roleRepository.findByRoleName(AppRole.ROLE_ADMIN)).thenReturn(Optional.of(adminRole));

        userRoleService.assignRole(2L, "ROLE_ADMIN", 1L);

        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void assignRole_userNotFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userRoleService.assignRole(99L, "SELLER", 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");
    }

    @Test
    void assignRole_invalidRole_throwsException() {
        assertThatThrownBy(() -> userRoleService.assignRole(2L, "SUPERUSER", 1L))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Invalid role");
    }

    @Test
    void assignRole_blankRole_throwsException() {
        assertThatThrownBy(() -> userRoleService.assignRole(2L, "   ", 1L))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("role is required");
    }

    @Test
    void assignRole_adminCannotChangeOwnRole_throwsException() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userRoleService.assignRole(2L, "SELLER", 2L))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("own role");
        verify(userRepository, never()).save(any(User.class));
    }
}
