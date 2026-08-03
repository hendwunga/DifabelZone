package difabelzone.backend.config.security;

public record OtpResendResult(boolean allowed, long retryAfterSeconds) {
}
