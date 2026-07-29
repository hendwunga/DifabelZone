package difabelzone.backend.dto.request;

import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

@Schema(description = "User registration request payload")
@Data
public class SignupRequest {
     @Schema(description = "Unique username", example = "user1")
     @NotBlank
     @Size(min = 3, max = 20)
     private String username;

     @Schema(description = "Email address", example = "user1@example.com")
     @NotBlank
     @Size(max = 50)
     @Email
     private String email;

     @Schema(description = "User roles", example = "[\"ROLE_SELLER\"]")
     private Set<String> role;

     @Schema(description = "Password (min 8 chars, must contain upper, lower, number, and special character)", example = "Password1!")
     @NotBlank
     @Size(min = 8, max = 40, message = "Password must be between 8 and 40 characters")
     @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
              message = "Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character")
     private String password;

     public Set<String> getRole() {
          return this.role;
     }

     public void setRole(Set<String> role) {
          this.role = role;
     }
}
