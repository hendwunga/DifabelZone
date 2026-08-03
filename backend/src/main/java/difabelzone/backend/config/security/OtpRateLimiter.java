package difabelzone.backend.config.security;

public interface OtpRateLimiter {

    OtpResendResult recordSend(String email);
}
