package com.explorenext.notification.push;

import com.explorenext.notification.config.AppProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpoPushClient {
    public static final String EXPO_PUSH_URL = "https://exp.host/--/api/v2/push/send";

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final RestClient.Builder restClientBuilder;

    public List<ExpoTicket> send(List<ExpoMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return List.of();
        }
        RestClient client = restClientBuilder.build();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        String accessToken = appProperties.getPush().getExpoAccessToken();
        if (accessToken != null && !accessToken.isBlank()) {
            headers.setBearerAuth(accessToken);
        }

        try {
            ResponseEntity<String> response = client.post()
                    .uri(EXPO_PUSH_URL)
                    .headers(h -> h.addAll(headers))
                    .body(messages)
                    .retrieve()
                    .toEntity(String.class);

            ExpoPushResponse parsed = objectMapper.readValue(response.getBody(), ExpoPushResponse.class);
            return parsed != null && parsed.data != null ? parsed.data : List.of();
        } catch (Exception e) {
            log.warn("Expo push send failed: {}", e.getMessage());
            throw new ExpoPushException("Expo push failed: " + e.getMessage(), e);
        }
    }

    public record ExpoMessage(String to, String title, String body, Map<String, Object> data) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExpoPushResponse {
        public List<ExpoTicket> data;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExpoTicket {
        public String status;
        public String id;
        public String message;
        public ExpoDetails details;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExpoDetails {
        public String error;
    }

    public static class ExpoPushException extends RuntimeException {
        public ExpoPushException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
