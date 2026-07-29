package difabelzone.backend.util;

import difabelzone.backend.config.security.UserDetailsImpl;
import difabelzone.backend.entity.AppRole;
import difabelzone.backend.entity.Role;
import difabelzone.backend.entity.User;
import difabelzone.backend.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthUtilTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthUtil authUtil;

    private User mockUser;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .userId(1L)
                .userName("testuser")
                .email("test@example.com")
                .password("encodedPassword")
                .build();
        mockUser.setRoles(new HashSet<>(List.of(new Role(AppRole.ROLE_USER))));

        UserDetailsImpl userDetails = UserDetailsImpl.build(mockUser);
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails, null,
                userDetails.getAuthorities()
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loggedInEmailReturnsCorrectEmail() {
        String email = authUtil.loggedInEmail();
        assertEquals("test@example.com", email);
        verifyNoInteractions(userRepository);
    }

    @Test
    void loggedInUserIdReturnsCorrectId() {
        Long userId = authUtil.loggedInUserId();
        assertEquals(1L, userId);
        verifyNoInteractions(userRepository);
    }

    @Test
    void loggedInUserReturnsCorrectUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(mockUser));

        User user = authUtil.loggedInUser();
        assertNotNull(user);
        assertEquals("testuser", user.getUserName());
        assertEquals("test@example.com", user.getEmail());
        verify(userRepository).findById(1L);
    }
}
