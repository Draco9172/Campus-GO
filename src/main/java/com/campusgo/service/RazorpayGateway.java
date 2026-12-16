package com.campusgo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

@Component
public class RazorpayGateway {
    private static final Logger log = LoggerFactory.getLogger(RazorpayGateway.class);
    private final RestClient client;
    private final String keyId;
    private final String keySecret;

    public RazorpayGateway(RestClient.Builder builder,
                           @Value("${razorpay.key-id:}") String keyId,
                           @Value("${razorpay.key-secret:}") String keySecret,
                           @Value("${razorpay.base-url:https://api.razorpay.com/v1}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    public String keyId() {
        requireCredentials();
        return keyId;
    }

    public String createOrder(Long campusOrderId, int amountPaise) {
        requireCredentials();
        Map<String, Object> payload = Map.of(
                "amount", amountPaise,
                "currency", "INR",
                "receipt", "campusgo-" + campusOrderId,
                "notes", Map.of("campusgo_order_id", campusOrderId.toString()));
        Object responseBody = call(() -> client.post().uri("/orders")
                .headers(headers -> headers.setBasicAuth(keyId, keySecret))
                .body(payload).retrieve().body(Object.class));
        if (!(responseBody instanceof Map<?, ?> response)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment provider returned an invalid order response");
        }
        String id = text(response.get("id"));
        int amount = number(response.get("amount"));
        String currency = text(response.get("currency"));
        if (id.isBlank() || amount != amountPaise || !"INR".equals(currency)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment provider returned an invalid order response");
        }
        return id;
    }

    public boolean verifyCheckoutSignature(String orderId, String paymentId, String providedSignature) {
        requireCredentials();
        if (providedSignature == null || !providedSignature.matches("(?i)[0-9a-f]{64}")) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            byte[] provided = HexFormat.of().parseHex(providedSignature);
            return MessageDigest.isEqual(expected, provided);
        } catch (Exception ex) {
            throw new IllegalStateException("Could not verify payment signature", ex);
        }
    }

    public CapturedPayment fetchPayment(String paymentId) {
        requireCredentials();
        Object responseBody = call(() -> client.get().uri("/payments/{id}", paymentId)
                .headers(headers -> headers.setBasicAuth(keyId, keySecret))
                .retrieve().body(Object.class));
        if (!(responseBody instanceof Map<?, ?> response)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment provider returned an invalid response");
        }
        return new CapturedPayment(text(response.get("id")), text(response.get("order_id")),
                number(response.get("amount")), text(response.get("currency")), text(response.get("status")));
    }

    private String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private int number(Object value) {
        if (value instanceof Number number) return number.intValue();
        try {
            return Integer.parseInt(text(value));
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private <T> T call(java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientException ex) {
            log.warn("Razorpay API request failed: {}", ex.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment provider request failed");
        }
    }

    private void requireCredentials() {
        if (keyId.isBlank() || keySecret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Razorpay test credentials are not configured");
        }
    }

    public record CapturedPayment(String id, String orderId, int amountPaise, String currency, String status) {}
}
