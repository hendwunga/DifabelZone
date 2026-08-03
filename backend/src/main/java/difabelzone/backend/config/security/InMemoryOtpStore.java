package difabelzone.backend.config.security;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile({"h2", "dev"})
public class InMemoryOtpStore implements OtpStore {

    private final Map<String, OtpEntry> store = new ConcurrentHashMap<>();

    private static class OtpEntry {
        final String code;
        final long expiresAt;
        int attempts;

        OtpEntry(String code, long expiresAt) {
            this.code = code;
            this.expiresAt = expiresAt;
        }
    }

    @Override
    public void saveOtp(String email, String code, long ttlMinutes) {
        long expiresAt = System.currentTimeMillis() + ttlMinutes * 60_000L;
        store.put(email, new OtpEntry(code, expiresAt));
    }

    @Override
    public String getOtp(String email) {
        OtpEntry entry = store.get(email);
        if (entry == null) return null;
        if (System.currentTimeMillis() > entry.expiresAt) {
            store.remove(email);
            return null;
        }
        return entry.code;
    }

    @Override
    public void deleteOtp(String email) {
        store.remove(email);
    }

    @Override
    public void incrementAttempts(String email) {
        OtpEntry entry = store.get(email);
        if (entry != null) {
            entry.attempts++;
        }
    }

    @Override
    public int getAttempts(String email) {
        OtpEntry entry = store.get(email);
        return entry != null ? entry.attempts : 0;
    }

    @Override
    public void resetAttempts(String email) {
        OtpEntry entry = store.get(email);
        if (entry != null) {
            entry.attempts = 0;
        }
    }
}
