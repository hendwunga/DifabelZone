package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "User profile response including DOB badge fields")
public record UserProfileDTO(
    @Schema(description = "User ID", example = "1")
    Long userId,
    @Schema(description = "Username", example = "user1")
    String userName,
    @Schema(description = "Email address", example = "user1@example.com")
    String email,
    @Schema(description = "Assigned roles", example = "[\"ROLE_USER\", \"ROLE_SELLER\"]")
    List<String> roles,
    @Schema(description = "Whether user has Disability-Owned Business badge", example = "true")
    Boolean isDisabilityOwned,
    @Schema(description = "Description of disability for DOB badge verification", example = "Wheelchair user since 2019")
    String disabilityDescription,
    @Schema(description = "Timestamp when badge was verified by admin")
    LocalDateTime badgeVerifiedAt
) {}
