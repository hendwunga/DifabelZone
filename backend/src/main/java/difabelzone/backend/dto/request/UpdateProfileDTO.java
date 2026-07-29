package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Profile update payload (all fields optional)")
public record UpdateProfileDTO(
    @Schema(description = "New username", example = "newuser1")
    @Size(min = 3, max = 20) String userName,
    @Schema(description = "New email", example = "newemail@example.com")
    @Email String email,
    @Schema(description = "New password (must contain uppercase, lowercase, number, special char)", example = "NewPass123!")
    @Size(min = 8, max = 40, message = "Password must be between 8 and 40 characters")
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
             message = "Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character") String password
) {}
