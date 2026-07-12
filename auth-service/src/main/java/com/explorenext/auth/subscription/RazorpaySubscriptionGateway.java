package com.explorenext.auth.subscription;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Subscription;
import com.razorpay.Utils;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RazorpaySubscriptionGateway {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    private RazorpayClient client;

    @PostConstruct
    void init() {
        AppProperties.RazorpayProperties cfg = appProperties.getRazorpay();
        if (cfg.isConfigured()) {
            try {
                client = new RazorpayClient(cfg.getKeyId(), cfg.getKeySecret());
                log.info("Razorpay subscription client initialized (keyId={})", mask(cfg.getKeyId()));
            } catch (RazorpayException ex) {
                throw new IllegalStateException("Failed to initialize Razorpay client", ex);
            }
        } else {
            log.warn("Razorpay subscription billing not configured — set RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET, RAZORPAY_PLAN_ID");
        }
    }

    public boolean isConfigured() {
        return client != null && appProperties.getRazorpay().isConfigured();
    }

    public String createSubscription(UUID userId, String userEmail) {
        requireClient();
        AppProperties.RazorpayProperties cfg = appProperties.getRazorpay();
        try {
            JSONObject options = new JSONObject();
            options.put("plan_id", cfg.getPlanId());
            options.put("customer_notify", 1);
            options.put("total_count", 120);
            JSONObject notes = new JSONObject();
            notes.put("userId", userId.toString());
            notes.put("plan", "premium");
            if (userEmail != null) {
                notes.put("email", userEmail);
            }
            options.put("notes", notes);

            Subscription subscription = client.subscriptions.create(options);
            String id = subscription.get("id");
            log.info("Created Razorpay subscription {} for user {}", id, userId);
            return id;
        } catch (RazorpayException ex) {
            log.error("Razorpay subscription creation failed for user {}: {}", userId, ex.getMessage());
            throw billingError("Failed to create subscription checkout");
        }
    }

    public RazorpaySubscriptionSnapshot fetchSubscription(String subscriptionId) {
        requireClient();
        try {
            Subscription sub = client.subscriptions.fetch(subscriptionId);
            return mapSubscription(sub);
        } catch (RazorpayException ex) {
            log.error("Failed to fetch Razorpay subscription {}: {}", subscriptionId, ex.getMessage());
            throw billingError("Could not verify subscription with payment provider");
        }
    }

    public void cancelAtPeriodEnd(String subscriptionId) {
        requireClient();
        try {
            JSONObject options = new JSONObject();
            options.put("cancel_at_cycle_end", 1);
            client.subscriptions.cancel(subscriptionId, options);
            log.info("Scheduled Razorpay subscription {} for cancel at period end", subscriptionId);
        } catch (RazorpayException ex) {
            log.error("Failed to cancel Razorpay subscription {}: {}", subscriptionId, ex.getMessage());
            throw billingError("Could not cancel subscription");
        }
    }

    public boolean verifySubscriptionPaymentSignature(String paymentId, String subscriptionId, String signature) {
        if (paymentId == null || subscriptionId == null || signature == null || signature.isBlank()) {
            return false;
        }
        String secret = appProperties.getRazorpay().getKeySecret();
        if (secret == null || secret.isBlank()) {
            return false;
        }
        try {
            JSONObject attributes = new JSONObject();
            attributes.put("razorpay_payment_id", paymentId);
            attributes.put("razorpay_subscription_id", subscriptionId);
            attributes.put("razorpay_signature", signature);
            return Utils.verifyPaymentSignature(attributes, secret);
        } catch (Exception ex) {
            String expected = hmacSha256Hex(paymentId + "|" + subscriptionId, secret);
            return constantTimeEquals(expected, signature);
        }
    }

    public boolean verifyWebhookSignature(String payload, String signature) {
        if (payload == null || signature == null || signature.isBlank()) {
            return false;
        }
        String webhookSecret = appProperties.getRazorpay().getWebhookSecret();
        if (webhookSecret == null || webhookSecret.isBlank()) {
            log.warn("Razorpay webhook secret is not configured");
            return false;
        }
        try {
            return Utils.verifyWebhookSignature(payload, signature, webhookSecret);
        } catch (Exception ex) {
            return constantTimeEquals(hmacSha256Hex(payload, webhookSecret), signature);
        }
    }

    public ParsedWebhookEvent parseWebhook(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            String eventId = text(root, "id");
            String eventType = text(root, "event");
            JsonNode subEntity = root.path("payload").path("subscription").path("entity");
            String subscriptionId = text(subEntity, "id");
            UUID userId = null;
            JsonNode notes = subEntity.path("notes");
            if (notes.hasNonNull("userId")) {
                try {
                    userId = UUID.fromString(notes.get("userId").asText());
                } catch (IllegalArgumentException ignored) {
                    // fall through
                }
            }
            // payment.failed (and similar) often nest only payment.entity with subscription_id.
            if (subscriptionId == null || subscriptionId.isBlank()) {
                JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
                subscriptionId = text(paymentEntity, "subscription_id");
                if (userId == null) {
                    JsonNode paymentNotes = paymentEntity.path("notes");
                    if (paymentNotes.hasNonNull("userId")) {
                        try {
                            userId = UUID.fromString(paymentNotes.get("userId").asText());
                        } catch (IllegalArgumentException ignored) {
                            // fall through
                        }
                    }
                }
                if (subEntity == null || subEntity.isMissingNode() || subEntity.isEmpty()) {
                    subEntity = paymentEntity;
                }
            }
            return new ParsedWebhookEvent(eventId, eventType, subscriptionId, userId, subEntity);
        } catch (Exception ex) {
            throw billingError("Invalid webhook payload");
        }
    }

    private RazorpaySubscriptionSnapshot mapSubscription(Subscription sub) {
        String status = String.valueOf(sub.get("status"));
        Instant currentStart = epochSeconds(sub.get("current_start"));
        Instant currentEnd = epochSeconds(sub.get("current_end"));
        boolean cancelAtEnd = sub.has("cancel_at_cycle_end") && Integer.valueOf(1).equals(sub.get("cancel_at_cycle_end"));
        UUID userId = null;
        if (sub.has("notes")) {
            Object notesObj = sub.get("notes");
            if (notesObj instanceof JSONObject notes && notes.has("userId")) {
                try {
                    userId = UUID.fromString(notes.getString("userId"));
                } catch (Exception ignored) {
                    // ignore
                }
            }
        }
        return new RazorpaySubscriptionSnapshot(
                String.valueOf(sub.get("id")),
                status,
                userId,
                currentStart,
                currentEnd,
                cancelAtEnd
        );
    }

    private static Instant epochSeconds(Object value) {
        if (value == null) {
            return null;
        }
        try {
            long sec = value instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(value));
            return sec > 0 ? Instant.ofEpochSecond(sec) : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return v == null || v.isNull() ? null : v.asText();
    }

    private RazorpayClient requireClient() {
        if (client == null) {
            throw billingError("Subscription billing is not configured");
        }
        return client;
    }

    private AuthException billingError(String message) {
        return new AuthException(message, ErrorCode.PAYMENT_ERROR, HttpStatus.BAD_GATEWAY);
    }

    private static String mask(String value) {
        if (value == null || value.length() < 8) {
            return "****";
        }
        return value.substring(0, 4) + "****" + value.substring(value.length() - 4);
    }

    private static String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC failed", ex);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        byte[] x = a.getBytes(StandardCharsets.UTF_8);
        byte[] y = b.getBytes(StandardCharsets.UTF_8);
        if (x.length != y.length) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < x.length; i++) {
            result |= x[i] ^ y[i];
        }
        return result == 0;
    }

    public record RazorpaySubscriptionSnapshot(
            String subscriptionId,
            String providerStatus,
            UUID userId,
            Instant currentPeriodStart,
            Instant currentPeriodEnd,
            boolean cancelAtPeriodEnd
    ) {
    }

    public record ParsedWebhookEvent(
            String eventId,
            String eventType,
            String subscriptionId,
            UUID userId,
            JsonNode subscriptionEntity
    ) {
    }
}
