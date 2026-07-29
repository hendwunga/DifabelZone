package difabelzone.backend.controller;

import difabelzone.backend.dto.request.UpdateProfileDTO;
import difabelzone.backend.dto.response.UserProfileDTO;
import difabelzone.backend.service.UserProfileService;
import difabelzone.backend.util.AuthUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "User Profile", description = "User profile management")
public class UserProfileController {

     private final UserProfileService userProfileService;

     private final AuthUtil authUtil;

     public UserProfileController(UserProfileService userProfileService, AuthUtil authUtil) {
          this.userProfileService = userProfileService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Get user profile", description = "Get the authenticated user's profile")
     @GetMapping("/users/profile")
     public ResponseEntity<UserProfileDTO> getProfile() {
          String email = authUtil.loggedInEmail();
          UserProfileDTO profile = userProfileService.getUserProfile(email);
          return new ResponseEntity<>(profile, HttpStatus.OK);
     }

     @Operation(summary = "Update user profile")
     @PutMapping("/users/profile")
     public ResponseEntity<UserProfileDTO> updateProfile(@Valid @RequestBody UpdateProfileDTO updateProfileDTO) {
          String email = authUtil.loggedInEmail();
          UserProfileDTO updatedProfile = userProfileService.updateUserProfile(email, updateProfileDTO);
          return new ResponseEntity<>(updatedProfile, HttpStatus.OK);
     }
}
