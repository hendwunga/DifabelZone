package difabelzone.backend.config;

import difabelzone.backend.config.security.InMemoryOtpRateLimiter;
import difabelzone.backend.config.security.OtpResendResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryOtpRateLimiterTest {

    @Test
    void recordSend_allowsFirstSend() {
        InMemoryOtpRateLimiter limiter = new InMemoryOtpRateLimiter(60, 60, 5);

        OtpResendResult result = limiter.recordSend("a@b.com");

        assertThat(result.allowed()).isTrue();
    }

    @Test
    void recordSend_blocksResendWithinCooldown() {
        InMemoryOtpRateLimiter limiter = new InMemoryOtpRateLimiter(60, 60, 5);
        limiter.recordSend("a@b.com");

        OtpResendResult result = limiter.recordSend("a@b.com");

        assertThat(result.allowed()).isFalse();
        assertThat(result.retryAfterSeconds()).isPositive();
    }

    @Test
    void recordSend_blocksAfterWindowMax() {
        InMemoryOtpRateLimiter limiter = new InMemoryOtpRateLimiter(0, 60, 2);
        limiter.recordSend("a@b.com");
        limiter.recordSend("a@b.com");

        OtpResendResult result = limiter.recordSend("a@b.com");

        assertThat(result.allowed()).isFalse();
    }

    @Test
    void recordSend_isPerEmail() {
        InMemoryOtpRateLimiter limiter = new InMemoryOtpRateLimiter(0, 60, 1);
        limiter.recordSend("a@b.com");

        OtpResendResult result = limiter.recordSend("c@b.com");

        assertThat(result.allowed()).isTrue();
    }
}
