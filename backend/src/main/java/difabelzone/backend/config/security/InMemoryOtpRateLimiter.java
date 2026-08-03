package difabelzone.backend.config.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile({"h2", "dev"})
public class InMemoryOtpRateLimiter implements OtpRateLimiter {

    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    private final long cooldownMs;
    private final long windowMs;
    private final int maxPerWindow;

    public InMemoryOtpRateLimiter(@Value("${app.otp.resend-cooldown-seconds:60}") long cooldownSeconds,
                                  @Value("${app.otp.resend-window-minutes:60}") long windowMinutes,
                                  @Value("${app.otp.resend-max-per-window:5}") int maxPerWindow) {
        this.cooldownMs = cooldownSeconds * 1000L;
        this.windowMs = windowMinutes * 60_000L;
        this.maxPerWindow = maxPerWindow;
    }

    @Override
    public OtpResendResult recordSend(String email) {
        Entry entry = store.computeIfAbsent(email.toLowerCase(), k -> new Entry());
        synchronized (entry) {
            long now = System.currentTimeMillis();

            long elapsedSinceLast = now - entry.lastSentAt;
            if (entry.lastSentAt > 0 && elapsedSinceLast < cooldownMs) {
                long retryAfter = (cooldownMs - elapsedSinceLast) / 1000L;
                return new OtpResendResult(false, Math.max(1, retryAfter));
            }

            if (now - entry.windowStart >= windowMs) {
                entry.windowStart = now;
                entry.count = 0;
            }

            if (entry.count >= maxPerWindow) {
                long retryAfter = (entry.windowStart + windowMs - now) / 1000L;
                return new OtpResendResult(false, Math.max(1, retryAfter));
            }

            entry.count++;
            entry.lastSentAt = now;
            return new OtpResendResult(true, 0);
        }
    }

    private static class Entry {
        long windowStart = System.currentTimeMillis();
        int count = 0;
        long lastSentAt = 0;
    }
}
