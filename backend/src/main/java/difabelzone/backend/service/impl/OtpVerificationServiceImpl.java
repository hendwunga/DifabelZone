package difabelzone.backend.service.impl;

import difabelzone.backend.config.security.OtpRateLimiter;
import difabelzone.backend.config.security.OtpResendResult;
import difabelzone.backend.config.security.OtpStore;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.EmailService;
import difabelzone.backend.service.OtpVerificationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Service
public class OtpVerificationServiceImpl implements OtpVerificationService {

    private final OtpStore otpStore;
    private final EmailService emailService;
    private final UserRepository userRepository;
    private final OtpRateLimiter otpRateLimiter;
    private final int expiryMinutes;
    private final int maxAttempts;
    private final SecureRandom random = new SecureRandom();

    public OtpVerificationServiceImpl(OtpStore otpStore,
                                      EmailService emailService,
                                      UserRepository userRepository,
                                      OtpRateLimiter otpRateLimiter,
                                      @Value("${app.otp.expiry-minutes:5}") int expiryMinutes,
                                      @Value("${app.otp.max-attempts:5}") int maxAttempts) {
        this.otpStore = otpStore;
        this.emailService = emailService;
        this.userRepository = userRepository;
        this.otpRateLimiter = otpRateLimiter;
        this.expiryMinutes = expiryMinutes;
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void sendOtp(String email) {
        OtpResendResult rateResult = otpRateLimiter.recordSend(email);
        if (!rateResult.allowed()) {
            throw new APIException("Too many OTP requests. Please try again in " + rateResult.retryAfterSeconds() + " seconds.");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        otpStore.saveOtp(email, code, expiryMinutes);
        emailService.sendVerificationOtp(email, code);
    }

    @Override
    public void verifyOtp(String email, String code) {
        String stored = otpStore.getOtp(email);
        if (stored == null) {
            throw new APIException("OTP has expired or does not exist. Please request a new OTP.");
        }

        if (otpStore.getAttempts(email) >= maxAttempts) {
            otpStore.deleteOtp(email);
            otpStore.resetAttempts(email);
            throw new APIException("Too many failed attempts. Please request a new OTP.");
        }

        if (!stored.equals(code)) {
            otpStore.incrementAttempts(email);
            throw new APIException("Invalid OTP code.");
        }

        otpStore.deleteOtp(email);
        otpStore.resetAttempts(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        user.setEmailVerified(true);
        userRepository.save(user);
    }
}
