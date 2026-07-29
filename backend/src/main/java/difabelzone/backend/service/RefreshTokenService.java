package difabelzone.backend.service;

import difabelzone.backend.entity.RefreshToken;

import java.util.Optional;

public interface RefreshTokenService {

    RefreshToken createRefreshToken(Long userId);

    Optional<RefreshToken> findByToken(String token);

    RefreshToken verifyExpiration(RefreshToken token);

    void revokeAllUserTokens(Long userId);

    void cleanupExpiredTokens();
}
