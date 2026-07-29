package difabelzone.backend.service.impl;

import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.User;
import difabelzone.backend.dto.request.UpdateProfileDTO;
import difabelzone.backend.dto.response.UserProfileDTO;
import difabelzone.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import difabelzone.backend.service.UserProfileService;

@Service
public class UserProfileServiceImpl implements UserProfileService {

     private final UserRepository userRepository;
     private final PasswordEncoder passwordEncoder;

     public UserProfileServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
          this.userRepository = userRepository;
          this.passwordEncoder = passwordEncoder;
     }

     @Override
     public UserProfileDTO getUserProfile(String email) {
          User user = userRepository.findByEmail(email)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
          return mapToDTO(user);
     }

     @Override
     public UserProfileDTO updateUserProfile(String email, UpdateProfileDTO updateProfileDTO) {
          User user = userRepository.findByEmail(email)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));

           if (updateProfileDTO.userName() != null && !updateProfileDTO.userName().isBlank()) {
                if (!user.getUserName().equals(updateProfileDTO.userName()) &&
                    userRepository.existsByUserName(updateProfileDTO.userName())) {
                     throw new APIException("Username already taken: " + updateProfileDTO.userName());
                }
                user.setUserName(updateProfileDTO.userName());
           }

           if (updateProfileDTO.email() != null && !updateProfileDTO.email().isBlank()) {
                if (!user.getEmail().equals(updateProfileDTO.email()) &&
                    userRepository.existsByEmail(updateProfileDTO.email())) {
                     throw new APIException("Email already taken: " + updateProfileDTO.email());
                }
                user.setEmail(updateProfileDTO.email());
           }

           if (updateProfileDTO.password() != null && !updateProfileDTO.password().isBlank()) {
                user.setPassword(passwordEncoder.encode(updateProfileDTO.password()));
           }

          User savedUser = userRepository.save(user);
          return mapToDTO(savedUser);
     }

      public UserProfileDTO mapToDTO(User user) {
          List<String> roles = user.getRoles().stream()
                  .map(role -> role.getRoleName().name())
                  .toList();
           return new UserProfileDTO(user.getUserId(), user.getUserName(), user.getEmail(), roles,
                   user.getIsDisabilityOwned(), user.getDisabilityDescription(), user.getBadgeVerifiedAt());
     }
}
