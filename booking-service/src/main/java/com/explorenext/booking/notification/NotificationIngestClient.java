package com.explorenext.booking.notification;

import com.explorenext.booking.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Sync HTTP client for notification-service ingest. Used by the outbox relay only.
 */
@Slf4j
@Component
public class NotificationIngestClient {

    private final RestClient restClient;
    private final String serviceKey;

    public NotificationIngestClient(AppProperties props) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(props.getNotificationServiceBaseUrl())
                .requestFactory(factory)
                .build();
        this.serviceKey = props.getInternalServiceKey();
    }

    public void ingest(
            UUID userId,
            String category,
            String type,
            String title,
            String body,
            String referenceId,
            String deepLink,
            String idempotencyKey,
            String sourceService) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("userId", userId);
        payload.put("category", category);
        payload.put("type", type);
        payload.put("title", title);
        payload.put("body", body);
        if (referenceId != null && !referenceId.isBlank()) {
            payload.put("referenceId", referenceId);
        }
        if (deepLink != null && !deepLink.isBlank()) {
            payload.put("deepLink", deepLink);
        }
        payload.put("idempotencyKey", idempotencyKey);
        payload.put("sourceService", sourceService);

        restClient.post()
                .uri("/internal/v1/notifications")
                .header("X-Service-Key", serviceKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }
}
