package difabelzone.backend.config.security;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class FailedLoginTracker {

    private final Map<String, AtomicInteger> attemptMap = new ConcurrentHashMap<>();

    private static final int MAX_ATTEMPTS = 3;

    public void recordFailed(String username) {
        attemptMap.computeIfAbsent(username.toLowerCase(), k -> new AtomicInteger(0)).incrementAndGet();
    }

    public void reset(String username) {
        attemptMap.remove(username.toLowerCase());
    }

    public boolean isCaptchaRequired(String username) {
        AtomicInteger count = attemptMap.get(username.toLowerCase());
        return count != null && count.get() >= MAX_ATTEMPTS;
    }

    public int getAttemptCount(String username) {
        AtomicInteger count = attemptMap.get(username.toLowerCase());
        return count != null ? count.get() : 0;
    }
}
