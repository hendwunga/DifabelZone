package difabelzone.backend.config.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@Profile("docker")
public class RedisOtpRateLimiter implements OtpRateLimiter {

    private static final String COUNTER_PREFIX = "otp:resend:";
    private static final String LAST_SENT_PREFIX = "otp:lastsent:";

    private final RedisTemplate<String, String> redisTemplate;
    private final long cooldownSeconds;
    private final long windowMinutes;
    private final int maxPerWindow;

    public RedisOtpRateLimiter(RedisTemplate<String, String> redisTemplate,
                               @Value("${app.otp.resend-cooldown-seconds:60}") long cooldownSeconds,
                               @Value("${app.otp.resend-window-minutes:60}") long windowMinutes,
                               @Value("${app.otp.resend-max-per-window:5}") int maxPerWindow) {
        this.redisTemplate = redisTemplate;
        this.cooldownSeconds = cooldownSeconds;
        this.windowMinutes = windowMinutes;
        this.maxPerWindow = maxPerWindow;
    }

    @Override
    public OtpResendResult recordSend(String email) {
        String key = COUNTER_PREFIX + email.toLowerCase();
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, windowMinutes, TimeUnit.MINUTES);
        }

        String lastSentRaw = redisTemplate.opsForValue().get(LAST_SENT_PREFIX + email.toLowerCase());
        if (lastSentRaw != null) {
            long elapsedSeconds = (System.currentTimeMillis() - Long.parseLong(lastSentRaw)) / 1000L;
            if (elapsedSeconds < cooldownSeconds) {
                return new OtpResendResult(false, Math.max(1, cooldownSeconds - elapsedSeconds));
            }
        }

        if (count != null && count > maxPerWindow) {
            Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            long retryAfter = ttl != null && ttl > 0 ? ttl : 60L;
            return new OtpResendResult(false, retryAfter);
        }

        redisTemplate.opsForValue().set(LAST_SENT_PREFIX + email.toLowerCase(),
                String.valueOf(System.currentTimeMillis()), windowMinutes, TimeUnit.MINUTES);
        return new OtpResendResult(true, 0);
    }
}
