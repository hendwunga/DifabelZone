package difabelzone.backend.service;

import difabelzone.backend.config.security.InMemoryOtpRateLimiter;
import difabelzone.backend.config.security.InMemoryOtpStore;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.OtpVerificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpVerificationServiceTest {

    private static final int EXPIRY_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 3;

    @Mock
    private EmailService emailService;

    @Mock
    private UserRepository userRepository;

    private InMemoryOtpStore otpStore;
    private OtpVerificationServiceImpl otpVerificationService;

    private User user;

    @BeforeEach
    void setUp() {
        otpStore = new InMemoryOtpStore();
        otpVerificationService = new OtpVerificationServiceImpl(otpStore, emailService, userRepository,
                new InMemoryOtpRateLimiter(0, 60, 5), EXPIRY_MINUTES, MAX_ATTEMPTS);

        user = new User("testuser", "test@example.com", "encoded");
        user.setUserId(1L);
        user.setEmailVerified(false);
    }

    @Test
    void sendOtp_storesSixDigitCodeAndSendsEmail() {
        otpVerificationService.sendOtp("test@example.com");

        String stored = otpStore.getOtp("test@example.com");
        assertThat(stored).isNotNull();
        assertThat(stored).matches("\\d{6}");
        verify(emailService, times(1)).sendVerificationOtp(eq("test@example.com"), eq(stored));
    }

    @Test
    void verifyOtp_success_marksEmailVerified() {
        otpVerificationService.sendOtp("test@example.com");
        String code = otpStore.getOtp("test@example.com");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        otpVerificationService.verifyOtp("test@example.com", code);

        assertThat(user.getEmailVerified()).isTrue();
        assertThat(otpStore.getOtp("test@example.com")).isNull();
        verify(userRepository, times(1)).save(user);
    }

    @Test
    void verifyOtp_wrongCode_throwsExceptionAndIncrementsAttempts() {
        otpVerificationService.sendOtp("test@example.com");

        assertThatThrownBy(() -> otpVerificationService.verifyOtp("test@example.com", "000000"))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Invalid OTP");

        assertThat(otpStore.getAttempts("test@example.com")).isEqualTo(1);
        assertThat(user.getEmailVerified()).isFalse();
        verify(userRepository, never()).save(any());
    }

    @Test
    void verifyOtp_tooManyAttempts_throwsExceptionAndDeletesOtp() {
        otpVerificationService.sendOtp("test@example.com");
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            otpStore.incrementAttempts("test@example.com");
        }

        assertThatThrownBy(() -> otpVerificationService.verifyOtp("test@example.com", "111111"))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Too many failed attempts");

        assertThat(otpStore.getOtp("test@example.com")).isNull();
    }

    @Test
    void verifyOtp_expiredOrMissing_throwsException() {
        assertThatThrownBy(() -> otpVerificationService.verifyOtp("test@example.com", "123456"))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("expired or does not exist");
    }

    @Test
    void verifyOtp_success_userNotFound_throwsException() {
        otpVerificationService.sendOtp("test@example.com");
        String code = otpStore.getOtp("test@example.com");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> otpVerificationService.verifyOtp("test@example.com", code))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");
    }

    @Test
    void sendOtp_blockedByCooldown_throwsExceptionAndDoesNotSendEmail() {
        OtpVerificationServiceImpl limitedService = new OtpVerificationServiceImpl(otpStore, emailService, userRepository,
                new InMemoryOtpRateLimiter(60, 60, 5), EXPIRY_MINUTES, MAX_ATTEMPTS);

        limitedService.sendOtp("test@example.com");
        verify(emailService, times(1)).sendVerificationOtp(anyString(), anyString());

        assertThatThrownBy(() -> limitedService.sendOtp("test@example.com"))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Too many OTP requests");

        verify(emailService, times(1)).sendVerificationOtp(anyString(), anyString());
    }
}
