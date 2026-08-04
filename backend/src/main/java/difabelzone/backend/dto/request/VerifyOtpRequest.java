package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Verify email OTP request payload")
public record VerifyOtpRequest(
    @Schema(description = "Email being verified", example = "user1@example.com")
    @NotBlank @Email @Size(max = 50) String email,
    @Schema(description = "6-digit verification code sent to the email", example = "482913")
    @NotBlank @Size(min = 6, max = 6) String otp
) {}
