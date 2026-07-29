package difabelzone.backend.config.security;

public interface TokenBlacklistService {
    void blacklistToken(String token, long expiryMs);
    boolean isTokenBlacklisted(String token);
    void cleanUp();
}
