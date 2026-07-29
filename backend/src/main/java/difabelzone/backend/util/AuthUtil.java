package difabelzone.backend.util;

import difabelzone.backend.config.security.UserDetailsImpl;
import difabelzone.backend.entity.User;
import difabelzone.backend.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthUtil {

     private final UserRepository userRepository;

     public AuthUtil(UserRepository userRepository) {
          this.userRepository = userRepository;
     }

     private UserDetailsImpl getPrincipal() {
          Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
          if (authentication != null && authentication.getPrincipal() instanceof UserDetailsImpl userDetails) {
               return userDetails;
          }
          return null;
     }

     public String loggedInEmail() {
          UserDetailsImpl principal = getPrincipal();
          return principal != null ? principal.getEmail() : null;
     }

     public Long loggedInUserId() {
          UserDetailsImpl principal = getPrincipal();
          return principal != null ? principal.getId() : null;
     }

     public User loggedInUser() {
          UserDetailsImpl principal = getPrincipal();
          if (principal == null) return null;
          return userRepository.findById(principal.getId()).orElse(null);
     }
}
