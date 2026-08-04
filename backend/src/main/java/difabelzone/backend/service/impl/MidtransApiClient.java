package difabelzone.backend.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

@Component
public class MidtransApiClient {

    private static final Logger log = LoggerFactory.getLogger(MidtransApiClient.class);

    private final String serverKey;
    private final boolean isProduction;
    private final RestClient snapClient;
    private final RestClient apiClient;

    public MidtransApiClient(@Value("${midtrans.server-key:}") String serverKey,
                             @Value("${midtrans.is-production:false}") boolean isProduction) {
        this.serverKey = serverKey;
        this.isProduction = isProduction;
        String authorization = "Basic " + Base64.getEncoder()
                .encodeToString((serverKey + ":").getBytes(StandardCharsets.UTF_8));
        this.snapClient = RestClient.builder()
                .baseUrl(isProduction
                        ? "https://app.midtrans.com/snap/v1/transactions"
                        : "https://app.sandbox.midtrans.com/snap/v1/transactions")
                .defaultHeader("Authorization", authorization)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.apiClient = RestClient.builder()
                .baseUrl(isProduction
                        ? "https://api.midtrans.com/v2"
                        : "https://api.sandbox.midtrans.com/v2")
                .defaultHeader("Authorization", authorization)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public boolean isEnabled() {
        return serverKey != null && !serverKey.isBlank();
    }

    public Map<String, Object> createSnapTransaction(Map<String, Object> payload) {
        return snapClient.post()
                .body(payload)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    public Map<String, Object> getTransactionStatus(String orderId) {
        return apiClient.get()
                .uri("/{orderId}/status", orderId)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    public boolean verifySignature(String orderId, String statusCode, String grossAmount, String signatureKey) {
        if (signatureKey == null) {
            return false;
        }
        String expected = sha512Hex(serverKey + orderId + statusCode + grossAmount);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signatureKey.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    private String sha512Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-512");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-512 not available", e);
        }
    }
}
