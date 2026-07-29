package difabelzone.backend.config.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Profile({"h2", "dev"})
public class InMemoryTokenBlacklistService implements TokenBlacklistService {

    private static final Logger log = LoggerFactory.getLogger(InMemoryTokenBlacklistService.class);
    private final Map<String, Long> blacklist = new ConcurrentHashMap<>();

    @Override
    public void blacklistToken(String token, long expiryMs) {
        blacklist.put(token, expiryMs);
    }

    @Override
    public boolean isTokenBlacklisted(String token) {
        Long expiry = blacklist.get(token);
        if (expiry == null) return false;
        if (System.currentTimeMillis() > expiry) {
            blacklist.remove(token);
            return false;
        }
        return true;
    }

    @Override
    @Scheduled(fixedRate = 3600000)
    public void cleanUp() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Long>> it = blacklist.entrySet().iterator();
        while (it.hasNext()) {
            if (now > it.next().getValue()) {
                it.remove();
            }
        }
        log.debug("Token blacklist cleanup complete. Size: {}", blacklist.size());
    }
}
