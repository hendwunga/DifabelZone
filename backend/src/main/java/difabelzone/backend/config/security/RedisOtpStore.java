package difabelzone.backend.config.security;

import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.concurrent.TimeUnit;

@Repository
@Profile("docker")
public class RedisOtpStore implements OtpStore {

    private static final String OTP_PREFIX = "otp:";
    private static final String ATTEMPTS_PREFIX = "otp:attempts:";

    private final RedisTemplate<String, String> redisTemplate;

    public RedisOtpStore(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void saveOtp(String email, String code, long ttlMinutes) {
        redisTemplate.opsForValue().set(OTP_PREFIX + email, code, ttlMinutes, TimeUnit.MINUTES);
        redisTemplate.delete(ATTEMPTS_PREFIX + email);
    }

    @Override
    public String getOtp(String email) {
        return redisTemplate.opsForValue().get(OTP_PREFIX + email);
    }

    @Override
    public void deleteOtp(String email) {
        redisTemplate.delete(OTP_PREFIX + email);
    }

    @Override
    public void incrementAttempts(String email) {
        redisTemplate.opsForValue().increment(ATTEMPTS_PREFIX + email);
    }

    @Override
    public int getAttempts(String email) {
        String value = redisTemplate.opsForValue().get(ATTEMPTS_PREFIX + email);
        return value != null ? Integer.parseInt(value) : 0;
    }

    @Override
    public void resetAttempts(String email) {
        redisTemplate.delete(ATTEMPTS_PREFIX + email);
    }
}
