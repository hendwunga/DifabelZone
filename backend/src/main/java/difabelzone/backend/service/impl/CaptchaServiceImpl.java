package difabelzone.backend.service.impl;

import difabelzone.backend.service.CaptchaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class CaptchaServiceImpl implements CaptchaService {

    private static final Logger log = LoggerFactory.getLogger(CaptchaServiceImpl.class);
    private static final String GOOGLE_VERIFY_URL = "https://www.google.com/recaptcha/api/siteverify";

    private final RestTemplate restTemplate;
    private final String secretKey;
    private final boolean enabled;

    public CaptchaServiceImpl(RestTemplateBuilder restTemplateBuilder,
                              @Value("${app.captcha.secret-key:}") String secretKey,
                              @Value("${app.captcha.enabled:false}") boolean enabled) {
        this.restTemplate = restTemplateBuilder.build();
        this.secretKey = secretKey;
        this.enabled = enabled;
    }

    @Override
    public boolean verifyToken(String token) {
        if (!enabled) {
            return true;
        }
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    GOOGLE_VERIFY_URL + "?secret={secret}&response={response}",
                    null,
                    Map.class,
                    secretKey,
                    token
            );
            Map body = response.getBody();
            boolean success = body != null && Boolean.TRUE.equals(body.get("success"));
            if (!success) {
                log.warn("Captcha verification failed: {}", body);
            }
            return success;
        } catch (Exception e) {
            log.error("Captcha verification error", e);
            return false;
        }
    }
}
