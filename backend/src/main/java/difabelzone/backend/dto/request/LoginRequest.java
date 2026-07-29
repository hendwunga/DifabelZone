package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Login request payload")
public record LoginRequest(
    @Schema(description = "Username or email for authentication", example = "user1")
    @NotBlank(message = "Username is required") String username,
    @Schema(description = "User password", example = "password123")
    @NotBlank(message = "Password is required") String password,
    @Schema(description = "CAPTCHA token (disabled in dev, required in production)", example = "")
    String captchaToken
) {}
