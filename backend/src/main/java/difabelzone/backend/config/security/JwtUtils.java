package difabelzone.backend.config.security;

import difabelzone.backend.config.security.UserDetailsImpl;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtils {
     private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

     private final TokenBlacklistService tokenBlacklistService;

     @Value("${spring.application.security.jwt.secret-key}")
     private String jwtSecret;

     @Value("${spring.application.security.jwt.expiration}")
     private int jwtExpirationMs;

      @Value("${spring.application.security.jwt.jwtCookieName}")
      private String jwtCookie;

      @Value("${spring.application.security.jwt.refresh-cookie-name:difabelZoneRefresh}")
      private String refreshCookieName;

      @Value("${spring.application.security.jwt.secure-cookie:true}")
      private boolean secureCookie;

     public JwtUtils(
         @Value("${spring.application.security.jwt.secret-key}") String jwtSecret,
         @Value("${spring.application.security.jwt.expiration}") int jwtExpirationMs,
         @Value("${spring.application.security.jwt.jwtCookieName}") String jwtCookie,
         @Value("${spring.application.security.jwt.refresh-cookie-name:difabelZoneRefresh}") String refreshCookieName,
         @Value("${spring.application.security.jwt.secure-cookie:true}") boolean secureCookie,
         TokenBlacklistService tokenBlacklistService) {
         this.jwtSecret = jwtSecret;
         this.jwtExpirationMs = jwtExpirationMs;
         this.jwtCookie = jwtCookie;
         this.refreshCookieName = refreshCookieName;
         this.secureCookie = secureCookie;
         this.tokenBlacklistService = tokenBlacklistService;
     }

     public String getJwtFromCookies(HttpServletRequest request) {
          Cookie cookie = WebUtils.getCookie(request, jwtCookie);
          if (cookie != null) {
               logger.debug("JWT cookie found for request");
               return cookie.getValue();
          } else {
               return null;
          }
     }

     public ResponseCookie generateJwtCookie(UserDetailsImpl userPrincipal) {
          String jwt = generateTokenFromUsername(userPrincipal.getUsername());
           ResponseCookie cookie = ResponseCookie.from(jwtCookie, jwt)
                   .path("/api/v1").maxAge(24 * 60 * 60)
                   .httpOnly(true)
                   .secure(secureCookie)
                   .sameSite("Lax")
                   .build();
           return cookie;
     }

      public ResponseCookie getCleanJwtCookie() {
           ResponseCookie cookie = ResponseCookie.from(jwtCookie, null)
                   .path("/api/v1")
                   .maxAge(0)
                   .build();
           return cookie;
      }

       public ResponseCookie generateRefreshTokenCookie(String refreshToken) {
            return ResponseCookie.from(refreshCookieName, refreshToken)
                    .path("/api/v1/auth")
                    .maxAge(7 * 24 * 60 * 60)
                    .httpOnly(true)
                    .secure(secureCookie)
                    .sameSite("Lax")
                    .build();
       }

      public ResponseCookie getCleanRefreshTokenCookie() {
           return ResponseCookie.from(refreshCookieName, null)
                   .path("/api/v1/auth")
                   .maxAge(0)
                   .build();
      }

      public String getRefreshTokenFromCookies(HttpServletRequest request) {
           Cookie cookie = WebUtils.getCookie(request, refreshCookieName);
           return cookie != null ? cookie.getValue() : null;
      }

     public void blacklistToken(String token) {
          try {
               Claims claims = Jwts.parser().verifyWith((SecretKey) key()).build()
                       .parseSignedClaims(token).getPayload();
               long expiryMs = claims.getExpiration().getTime();
               tokenBlacklistService.blacklistToken(token, expiryMs);
          } catch (Exception e) {
               tokenBlacklistService.blacklistToken(token, System.currentTimeMillis() + jwtExpirationMs);
          }
     }

     public boolean isTokenBlacklisted(String token) {
          return tokenBlacklistService.isTokenBlacklisted(token);
     }

     public String generateTokenFromUsername(String username) {
          return Jwts.builder()
                  .subject(username)
                  .issuedAt(new Date())
                  .expiration(new Date((new Date()).getTime() + jwtExpirationMs))
                  .signWith(key())
                  .compact();
     }


     public String getUserNameFromJwtToken(String token) {
          return Jwts.parser()
                  .verifyWith((SecretKey) key())
                  .build().parseSignedClaims(token)
                  .getPayload().getSubject();
     }

     private Key key() {
          return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
     }

     public boolean validateJwtToken(String authToken) {
          try {
               if (isTokenBlacklisted(authToken)) {
                    logger.error("JWT token is blacklisted");
                    return false;
               }
                              Jwts.parser().verifyWith((SecretKey) key()).build().parseSignedClaims(authToken);
               return true;
          } catch (MalformedJwtException e) {
               logger.error("Invalid JWT token: {}", e.getMessage());
          } catch (ExpiredJwtException e) {
               logger.error("JWT token is expired: {}", e.getMessage());
          } catch (UnsupportedJwtException e) {
               logger.error("JWT token is unsupported: {}", e.getMessage());
          } catch (IllegalArgumentException e) {
               logger.error("JWT claims string is empty: {}", e.getMessage());
          }
          return false;
     }
}
