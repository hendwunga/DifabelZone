package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Send/resend email verification OTP request payload")
public record SendOtpRequest(
    @Schema(description = "Email to send the verification code to", example = "user1@example.com")
    @NotBlank @Email @Size(max = 50) String email
) {}
