package difabelzone.backend.controller;

import difabelzone.backend.dto.response.UserProfileDTO;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.UserProfileService;
import difabelzone.backend.util.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@Tag(name = "Admin Badge", description = "Admin manages Disability-Owned Business (DOB) badge verification")
public class AdminBadgeController {

    private final UserRepository userRepository;
    private final UserProfileService userProfileService;
    private final AuthUtil authUtil;

    public AdminBadgeController(UserRepository userRepository, UserProfileService userProfileService, AuthUtil authUtil) {
        this.userRepository = userRepository;
        this.userProfileService = userProfileService;
        this.authUtil = authUtil;
    }

    @Operation(summary = "List pending badge verifications")
    @GetMapping("/admin/badges/pending")
    public ResponseEntity<List<UserProfileDTO>> getPendingBadges() {
        List<User> users = userRepository.findByIsDisabilityOwnedTrueAndBadgeVerifiedAtIsNull();
        List<UserProfileDTO> dtos = users.stream()
                .map(userProfileService::mapToDTO)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    @Operation(summary = "Approve DOB badge for a user")
    @PostMapping("/admin/badges/{userId}/approve")
    public ResponseEntity<UserProfileDTO> approveBadge(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));
        user.setIsDisabilityOwned(true);
        user.setBadgeVerifiedAt(LocalDateTime.now());
        userRepository.save(user);
        return ResponseEntity.ok(userProfileService.mapToDTO(user));
    }

    @Operation(summary = "Reject/remove DOB badge for a user")
    @PostMapping("/admin/badges/{userId}/reject")
    public ResponseEntity<UserProfileDTO> rejectBadge(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));
        user.setIsDisabilityOwned(false);
        user.setDisabilityDescription(null);
        user.setBadgeVerifiedAt(null);
        userRepository.save(user);
        return ResponseEntity.ok(userProfileService.mapToDTO(user));
    }

    @Operation(summary = "Register as DOB (seller) — request badge")
    @PostMapping("/users/badges/request")
    public ResponseEntity<UserProfileDTO> requestBadge(@RequestBody String disabilityDescription) {
        Long userId = authUtil.loggedInUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));
        user.setIsDisabilityOwned(true);
        user.setDisabilityDescription(disabilityDescription);
        user.setBadgeVerifiedAt(null);
        userRepository.save(user);
        return ResponseEntity.ok(userProfileService.mapToDTO(user));
    }
}
