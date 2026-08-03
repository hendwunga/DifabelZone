package difabelzone.backend.controller;

import difabelzone.backend.dto.request.SendOtpRequest;
import difabelzone.backend.dto.request.VerifyOtpRequest;
import difabelzone.backend.dto.response.MessageResponse;
import difabelzone.backend.service.OtpVerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("auth")
@Tag(name = "Email Verification", description = "Email verification via 6-digit OTP")
public class EmailVerificationController {

    private final OtpVerificationService otpVerificationService;

    public EmailVerificationController(OtpVerificationService otpVerificationService) {
        this.otpVerificationService = otpVerificationService;
    }

    @Operation(summary = "Send/resend verification OTP", description = "Send a 6-digit verification code to the email")
    @PostMapping("/send-otp")
    public ResponseEntity<MessageResponse> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        otpVerificationService.sendOtp(request.email());
        return ResponseEntity.ok(new MessageResponse("OTP sent to your email. Please check your inbox."));
    }

    @Operation(summary = "Verify email with OTP", description = "Verify the email address with the 6-digit code received")
    @PostMapping("/verify-otp")
    public ResponseEntity<MessageResponse> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        otpVerificationService.verifyOtp(request.email(), request.otp());
        return ResponseEntity.ok(new MessageResponse("Email verified successfully! You can now sign in."));
    }
}
