package com.explorenext.booking.finance.payment;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.spi.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.razorpay.Order;
import com.razorpay.Payment;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Refund;
import com.razorpay.Utils;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;

/**
 * Production Razorpay gateway. Creates Orders for Checkout, verifies payment and webhook
 * signatures, captures (when needed), refunds, and looks up payments/orders via the official SDK.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RazorpayPaymentProvider implements PaymentProvider {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    private RazorpayClient client;

    @PostConstruct
    void initClient() {
        AppProperties.RazorpayProperties rzp = appProperties.getPayment().getRazorpay();
        if (rzp.isConfigured()) {
            try {
                this.client = new RazorpayClient(rzp.getKeyId(), rzp.getKeySecret());
                log.info("Razorpay client initialized (keyId={})", mask(rzp.getKeyId()));
            } catch (RazorpayException ex) {
                throw new IllegalStateException("Failed to initialize Razorpay client", ex);
            }
        } else {
            log.info("Razorpay credentials not configured — provider registered but inactive until keys are set");
        }
    }

    @Override
    public PaymentProviderType providerType() {
        return PaymentProviderType.RAZORPAY;
    }

    @Override
    public PaymentIntentResult createPaymentIntent(PaymentIntentRequest request) {
        RazorpayClient rzp = requireClient();
        AppProperties.RazorpayProperties cfg = appProperties.getPayment().getRazorpay();
        try {
            long amountPaise = toMinorUnits(request.amount());
            String receipt = buildReceipt(request);
            JSONObject options = new JSONObject();
            options.put("amount", amountPaise);
            options.put("currency", request.currency() != null ? request.currency() : "INR");
            options.put("receipt", receipt);
            options.put("payment_capture", 1);
            JSONObject notes = new JSONObject();
            notes.put("financeOrderId", request.orderId().toString());
            if (request.metadata() != null) {
                for (Map.Entry<String, String> e : request.metadata().entrySet()) {
                    if (e.getKey() != null && e.getValue() != null) {
                        notes.put(e.getKey(), e.getValue());
                    }
                }
            }
            options.put("notes", notes);

            Order order = rzp.orders.create(options);
            String orderId = order.get("id");
            log.info("Created Razorpay order {} for finance order {} amount={} {}",
                    orderId, request.orderId(), request.amount(), request.currency());

            return new PaymentIntentResult(
                    null,
                    orderId,
                    cfg.getKeyId(),
                    "CREATED",
                    cfg.getKeyId(),
                    request.amount(),
                    request.currency(),
                    receipt
            );
        } catch (RazorpayException ex) {
            log.error("Razorpay order creation failed for {}: {}", request.orderId(), ex.getMessage());
            throw new BookingException("Failed to create Razorpay order: " + safeMessage(ex),
                    HttpStatus.BAD_GATEWAY);
        }
    }

    @Override
    public PaymentCaptureResult capturePayment(String providerPaymentId, BigDecimal amount) {
        RazorpayClient rzp = requireClient();
        try {
            Payment payment = rzp.payments.fetch(providerPaymentId);
            String status = payment.get("status");
            if ("captured".equalsIgnoreCase(status)) {
                return new PaymentCaptureResult("CAPTURED", fromMinorUnits(payment.get("amount")));
            }
            if ("authorized".equalsIgnoreCase(status)) {
                JSONObject captureOpts = new JSONObject();
                captureOpts.put("amount", toMinorUnits(amount));
                captureOpts.put("currency", String.valueOf(payment.get("currency")));
                Payment captured = rzp.payments.capture(providerPaymentId, captureOpts);
                return new PaymentCaptureResult("CAPTURED", fromMinorUnits(captured.get("amount")));
            }
            throw new BookingException("Payment not capturable in status " + status, HttpStatus.BAD_REQUEST);
        } catch (RazorpayException ex) {
            throw new BookingException("Razorpay capture failed: " + safeMessage(ex), HttpStatus.BAD_GATEWAY);
        }
    }

    @Override
    public RefundResult refundPayment(String providerPaymentId, BigDecimal amount, String reason) {
        return refundPayment(providerPaymentId, amount, reason, null);
    }

    @Override
    public RefundResult refundPayment(String providerPaymentId, BigDecimal amount, String reason,
                                      String idempotencyKey) {
        requireClient();
        String stableKey = sanitizeRefundIdempotencyKey(idempotencyKey);
        java.util.Optional<RefundResult> existing = findRefundByIdempotencyKey(providerPaymentId, stableKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        try {
            return createRefundWithIdempotencyHeader(providerPaymentId, amount, reason, stableKey);
        } catch (BookingException ex) {
            // Timeout / network uncertainty: recover by listing refunds before failing.
            java.util.Optional<RefundResult> recovered = findRefundByIdempotencyKey(providerPaymentId, stableKey);
            if (recovered.isPresent()) {
                log.warn("Recovered Razorpay refund after uncertain outcome paymentId={} (no secrets logged)",
                        mask(providerPaymentId));
                return recovered.get();
            }
            throw ex;
        }
    }

    @Override
    public java.util.Optional<RefundResult> findRefundByIdempotencyKey(String providerPaymentId,
                                                                       String idempotencyKey) {
        if (providerPaymentId == null || providerPaymentId.isBlank()
                || idempotencyKey == null || idempotencyKey.isBlank()) {
            return java.util.Optional.empty();
        }
        String key = sanitizeRefundIdempotencyKey(idempotencyKey);
        RazorpayClient rzp = requireClient();
        try {
            java.util.List<Refund> refunds = rzp.payments.fetchAllRefunds(providerPaymentId);
            if (refunds == null) {
                return java.util.Optional.empty();
            }
            for (Refund refund : refunds) {
                if (matchesIdempotency(refund, key)) {
                    return java.util.Optional.of(toRefundResult(refund));
                }
            }
            return java.util.Optional.empty();
        } catch (RazorpayException ex) {
            log.warn("Failed listing Razorpay refunds for recovery: {}", safeMessage(ex));
            return java.util.Optional.empty();
        }
    }

    /**
     * Creates a refund using Razorpay's {@code X-Refund-Idempotency} header (not notes-only).
     * Concurrent-safe: uses a dedicated OkHttp call rather than mutating global ApiUtils headers.
     */
    private RefundResult createRefundWithIdempotencyHeader(String providerPaymentId, BigDecimal amount,
                                                           String reason, String stableKey) {
        AppProperties.RazorpayProperties cfg = appProperties.getPayment().getRazorpay();
        try {
            JSONObject body = new JSONObject();
            body.put("amount", toMinorUnits(amount));
            if (stableKey != null) {
                body.put("receipt", stableKey.length() > 40 ? stableKey.substring(0, 40) : stableKey);
            }
            JSONObject notes = new JSONObject();
            if (reason != null && !reason.isBlank()) {
                notes.put("reason", reason.length() > 200 ? reason.substring(0, 200) : reason);
            }
            if (stableKey != null) {
                notes.put("idempotency_key", stableKey);
            }
            if (notes.length() > 0) {
                body.put("notes", notes);
            }

            String credential = java.util.Base64.getEncoder().encodeToString(
                    (cfg.getKeyId() + ":" + cfg.getKeySecret()).getBytes(StandardCharsets.UTF_8));
            okhttp3.Request.Builder req = new okhttp3.Request.Builder()
                    .url("https://api.razorpay.com/v1/payments/" + providerPaymentId + "/refund")
                    .header("Authorization", "Basic " + credential)
                    .header("Content-Type", "application/json")
                    .post(okhttp3.RequestBody.create(body.toString(),
                            okhttp3.MediaType.parse("application/json")));
            if (stableKey != null) {
                req.header("X-Refund-Idempotency", stableKey);
            }

            try (okhttp3.Response response = new okhttp3.OkHttpClient.Builder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                    .newCall(req.build())
                    .execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";
                if (response.code() == 409) {
                    // Concurrent in-flight identical request — recover via list.
                    return findRefundByIdempotencyKey(providerPaymentId, stableKey)
                            .orElseThrow(() -> new BookingException(
                                    "Razorpay refund conflict — retry shortly",
                                    HttpStatus.CONFLICT, "REFUND_IN_FLIGHT"));
                }
                if (!response.isSuccessful()) {
                    throw new BookingException("Razorpay refund failed: HTTP " + response.code(),
                            HttpStatus.BAD_GATEWAY);
                }
                JSONObject json = new JSONObject(responseBody);
                String refundId = json.optString("id", null);
                String status = json.optString("status", "processed");
                BigDecimal refunded = fromMinorUnits(json.optLong("amount"));
                return new RefundResult(refundId, mapRefundStatus(status), refunded);
            }
        } catch (BookingException ex) {
            throw ex;
        } catch (java.io.IOException ex) {
            throw new BookingException("Razorpay refund transport error: " + safeMessage(ex),
                    HttpStatus.BAD_GATEWAY, "REFUND_PROVIDER_UNCERTAIN");
        } catch (Exception ex) {
            throw new BookingException("Razorpay refund failed: " + safeMessage(ex), HttpStatus.BAD_GATEWAY);
        }
    }

    private static boolean matchesIdempotency(Refund refund, String key) {
        if (key == null || key.isBlank() || refund == null) {
            return false;
        }
        try {
            String receipt = refund.has("receipt") ? String.valueOf(refund.get("receipt")) : null;
            if (key.equals(receipt) || (receipt != null && key.startsWith(receipt))) {
                return true;
            }
            Object notesObj = refund.has("notes") ? refund.get("notes") : null;
            if (notesObj instanceof JSONObject notes) {
                String noteKey = notes.optString("idempotency_key", null);
                return key.equals(noteKey);
            }
        } catch (Exception ignored) {
            return false;
        }
        return false;
    }

    private RefundResult toRefundResult(Refund refund) {
        String refundId = refund.get("id");
        String status = refund.get("status");
        BigDecimal refunded = fromMinorUnits(refund.get("amount"));
        return new RefundResult(refundId, mapRefundStatus(status), refunded);
    }

    /**
     * Razorpay {@code X-Refund-Idempotency} requires ≥10 chars of [A-Za-z0-9_-].
     */
    public static String sanitizeRefundIdempotencyKey(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String cleaned = raw.replaceAll("[^A-Za-z0-9_-]", "_");
        if (cleaned.length() < 10) {
            cleaned = (cleaned + "_explorenext").substring(0, Math.min(64, cleaned.length() + 12));
        }
        return cleaned.length() > 64 ? cleaned.substring(0, 64) : cleaned;
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature, String secret) {
        if (payload == null || signature == null || signature.isBlank()) {
            return false;
        }
        String webhookSecret = secret != null && !secret.isBlank()
                ? secret
                : appProperties.getPayment().getRazorpay().getWebhookSecret();
        if (webhookSecret == null || webhookSecret.isBlank()) {
            log.warn("Razorpay webhook secret is not configured");
            return false;
        }
        try {
            return Utils.verifyWebhookSignature(payload, signature, webhookSecret);
        } catch (Exception ex) {
            // Fallback: manual HMAC-SHA256 (Razorpay webhook = HMAC of raw body)
            return constantTimeEquals(hmacSha256Hex(payload, webhookSecret), signature);
        }
    }

    @Override
    public boolean verifyPaymentSignature(String providerOrderId, String providerPaymentId, String signature) {
        if (providerOrderId == null || providerPaymentId == null || signature == null) {
            return false;
        }
        String keySecret = appProperties.getPayment().getRazorpay().getKeySecret();
        if (keySecret == null || keySecret.isBlank()) {
            return false;
        }
        try {
            JSONObject attributes = new JSONObject();
            attributes.put("razorpay_order_id", providerOrderId);
            attributes.put("razorpay_payment_id", providerPaymentId);
            attributes.put("razorpay_signature", signature);
            return Utils.verifyPaymentSignature(attributes, keySecret);
        } catch (Exception ex) {
            String expected = hmacSha256Hex(providerOrderId + "|" + providerPaymentId, keySecret);
            return constantTimeEquals(expected, signature);
        }
    }

    @Override
    public WebhookParseResult parseWebhook(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            String eventId = text(root, "id");
            String eventType = text(root, "event");
            JsonNode entity = root.path("payload");
            // Razorpay nests entity under payload.<resource>.entity
            JsonNode paymentEntity = entity.path("payment").path("entity");
            JsonNode orderEntity = entity.path("order").path("entity");
            JsonNode refundEntity = entity.path("refund").path("entity");

            String providerPaymentId = text(paymentEntity, "id");
            String providerOrderId = text(paymentEntity, "order_id");
            if (providerOrderId == null) {
                providerOrderId = text(orderEntity, "id");
            }
            String providerRefundId = text(refundEntity, "id");
            if (providerPaymentId == null && refundEntity.has("payment_id")) {
                providerPaymentId = text(refundEntity, "payment_id");
            }

            String status = mapEventToStatus(eventType, paymentEntity, orderEntity, refundEntity);
            BigDecimal amount = null;
            String currency = null;
            if (!paymentEntity.isMissingNode()) {
                amount = minorToMajor(paymentEntity.get("amount"));
                currency = text(paymentEntity, "currency");
            } else if (!orderEntity.isMissingNode()) {
                amount = minorToMajor(orderEntity.get("amount"));
                currency = text(orderEntity, "currency");
            } else if (!refundEntity.isMissingNode()) {
                amount = minorToMajor(refundEntity.get("amount"));
                currency = text(refundEntity, "currency");
            }

            return new WebhookParseResult(
                    eventId, eventType, providerPaymentId, providerOrderId, providerRefundId,
                    status, amount, currency);
        } catch (Exception ex) {
            log.warn("Failed to parse Razorpay webhook: {}", ex.getMessage());
            return new WebhookParseResult(null, "razorpay.unknown", null, null, null, "UNKNOWN", null, null);
        }
    }

    @Override
    public PaymentLookupResult lookupPayment(String providerPaymentId) {
        RazorpayClient rzp = requireClient();
        try {
            Payment payment = rzp.payments.fetch(providerPaymentId);
            return new PaymentLookupResult(
                    payment.get("id"),
                    payment.get("order_id"),
                    mapPaymentStatus(payment.get("status")),
                    fromMinorUnits(payment.get("amount")),
                    payment.get("currency"),
                    payment.has("method") ? payment.get("method") : null
            );
        } catch (RazorpayException ex) {
            throw new BookingException("Razorpay payment lookup failed: " + safeMessage(ex),
                    HttpStatus.BAD_GATEWAY);
        }
    }

    @Override
    public PaymentLookupResult lookupOrder(String providerOrderId) {
        RazorpayClient rzp = requireClient();
        try {
            Order order = rzp.orders.fetch(providerOrderId);
            return new PaymentLookupResult(
                    null,
                    order.get("id"),
                    mapOrderStatus(order.get("status")),
                    fromMinorUnits(order.get("amount")),
                    order.get("currency"),
                    null
            );
        } catch (RazorpayException ex) {
            throw new BookingException("Razorpay order lookup failed: " + safeMessage(ex),
                    HttpStatus.BAD_GATEWAY);
        }
    }

    private RazorpayClient requireClient() {
        if (client == null) {
            throw new BookingException(
                    "Razorpay is not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        return client;
    }

    private static String buildReceipt(PaymentIntentRequest request) {
        String orderNumber = request.metadata() != null ? request.metadata().get("orderNumber") : null;
        String base = orderNumber != null ? orderNumber : request.orderId().toString().replace("-", "");
        // Razorpay receipt max length is 40
        return base.length() > 40 ? base.substring(0, 40) : base;
    }

    private static long toMinorUnits(BigDecimal amount) {
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    private static BigDecimal fromMinorUnits(Object minor) {
        if (minor == null) {
            return BigDecimal.ZERO;
        }
        long value = minor instanceof Number n ? n.longValue() : Long.parseLong(minor.toString());
        return BigDecimal.valueOf(value, 2);
    }

    private static BigDecimal minorToMajor(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return BigDecimal.valueOf(node.asLong(), 2);
    }

    private static String mapEventToStatus(String eventType, JsonNode payment, JsonNode order, JsonNode refund) {
        if (eventType == null) {
            return "UNKNOWN";
        }
        return switch (eventType) {
            case "payment.authorized" -> "AUTHORIZED";
            case "payment.captured", "order.paid" -> "CAPTURED";
            case "payment.failed" -> "FAILED";
            case "refund.created", "refund.processed" -> "REFUNDED";
            case "refund.failed" -> "REFUND_FAILED";
            default -> {
                if (!payment.isMissingNode()) {
                    yield mapPaymentStatus(text(payment, "status"));
                }
                if (!order.isMissingNode()) {
                    yield mapOrderStatus(text(order, "status"));
                }
                if (!refund.isMissingNode()) {
                    yield mapRefundStatus(text(refund, "status"));
                }
                yield "UNKNOWN";
            }
        };
    }

    private static String mapPaymentStatus(String status) {
        if (status == null) return "UNKNOWN";
        return switch (status.toLowerCase()) {
            case "created" -> "PENDING";
            case "authorized" -> "AUTHORIZED";
            case "captured" -> "CAPTURED";
            case "failed" -> "FAILED";
            case "refunded" -> "REFUNDED";
            default -> status.toUpperCase();
        };
    }

    private static String mapOrderStatus(String status) {
        if (status == null) return "UNKNOWN";
        return switch (status.toLowerCase()) {
            case "created", "attempted" -> "PENDING";
            case "paid" -> "CAPTURED";
            default -> status.toUpperCase();
        };
    }

    private static String mapRefundStatus(String status) {
        if (status == null) return "REFUNDED";
        return switch (status.toLowerCase()) {
            case "processed", "completed" -> "REFUNDED";
            case "pending", "created" -> "PENDING";
            case "failed" -> "FAILED";
            default -> status.toUpperCase();
        };
    }

    private static String text(JsonNode node, String field) {
        if (node == null || node.isMissingNode()) {
            return null;
        }
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            return "";
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return java.security.MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8));
    }

    private static String mask(String keyId) {
        if (keyId == null || keyId.length() < 8) {
            return "****";
        }
        return keyId.substring(0, 8) + "…";
    }

    private static String safeMessage(Exception ex) {
        String msg = ex.getMessage();
        if (msg == null) {
            return ex.getClass().getSimpleName();
        }
        // Never leak secrets from provider error bodies
        return msg.replaceAll("(?i)(key|secret|signature)=\\S+", "$1=***");
    }
}
