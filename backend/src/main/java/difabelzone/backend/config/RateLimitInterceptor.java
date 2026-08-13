package difabelzone.backend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);

    private final Map<String, RateLimitInfo> requestCounts = new ConcurrentHashMap<>();
    private final Map<String, RateLimitInfo> authRequestCounts = new ConcurrentHashMap<>();

    @Value("${app.rate-limit.default-max:60}")
    private int defaultMaxRequests;

    @Value("${app.rate-limit.auth-max:10}")
    private int authMaxRequests;

    @Value("${app.rate-limit.trust-forwarded-for:false}")
    private boolean trustForwardedFor;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String clientIp = getClientIp(request);
        String path = request.getRequestURI();
        boolean isAuthEndpoint = path.contains("/auth/");

        Map<String, RateLimitInfo> counterMap = isAuthEndpoint ? authRequestCounts : requestCounts;
        int maxRequests = isAuthEndpoint ? authMaxRequests : defaultMaxRequests;

        RateLimitInfo info = counterMap.compute(clientIp, (key, existing) -> {
            if (existing == null || existing.isExpired()) {
                return new RateLimitInfo();
            }
            return existing;
        });

        int currentCount = info.incrementAndGet();
        if (currentCount > maxRequests) {
            log.warn("Rate limit exceeded for IP: {} on path: {} (count: {}/{})", clientIp, path, currentCount - 1, maxRequests);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            try {
                response.getWriter().write(
                        "{\"message\":\"Too many requests. Please try again later.\",\"status\":false,\"retryAfter\":\"60 seconds\"}");
            } catch (Exception ignored) {}
            return false;
        }

        response.setHeader("X-RateLimit-Limit", String.valueOf(maxRequests));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(maxRequests - currentCount));
        return true;
    }

    private String getClientIp(HttpServletRequest request) {
        if (trustForwardedFor) {
            String xForwardedFor = request.getHeader("X-Forwarded-For");
            if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
                return xForwardedFor.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }

    private static class RateLimitInfo {
        private final AtomicInteger count = new AtomicInteger(0);
        private final long windowStart = System.currentTimeMillis();

        int incrementAndGet() {
            return count.incrementAndGet();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - windowStart > 60_000;
        }
    }
}
