package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * Calls auth-service internal APIs for user lifecycle management.
 *
 * Failures are logged but never propagate — partner approval/suspension must
 * succeed even when auth-service is temporarily unreachable (eventual consistency).
 * The operator should monitor WARN logs and replay if auth-service was down.
 *
 * Timeouts: 3 s connect, 5 s read — prevents Tomcat thread exhaustion under
 * auth-service downtime or network partition.
 */
@Slf4j
@Component
public class AuthInternalClient {

    private final RestClient restClient;
    private final String serviceKey;

    public AuthInternalClient(AppProperties props) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(props.getAuthServiceBaseUrl())
                .requestFactory(factory)
                .build();
        this.serviceKey = props.getInternalServiceKey();
    }

    /**
     * Activates the user account in auth-service and stores the booking partner linkage.
     * The auth-service will set user.active=true, bookingPartnerId, and bookingPartnerStatus=APPROVED
     * so subsequent JWTs carry partner claims without a cross-service call.
     *
     * @param bookingPartnerId the Partner UUID from this (booking) service — stored on the user row
     */
    public void activateUser(UUID userId, UUID bookingPartnerId) {
        try {
            restClient.post()
                    .uri("/api/v1/internal/users/{id}/activate", userId)
                    .header("X-Service-Key", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ActivateUserRequest(bookingPartnerId))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Activated user {} with bookingPartnerId {} in auth-service", userId, bookingPartnerId);
        } catch (Exception e) {
            log.warn("Failed to activate user {} in auth-service: {}", userId, e.getMessage());
        }
    }

    @Data
    static class ActivateUserRequest {
        private final UUID bookingPartnerId;
    }

    /**
     * Called once when a new partner profile is created in booking-service (status=PENDING).
     * Stores bookingPartnerId on the user row in auth-service without changing user.active,
     * so subsequent JWTs carry the link from the very first login after onboarding.
     */
    public void linkPartner(UUID userId, UUID bookingPartnerId) {
        try {
            restClient.post()
                    .uri("/api/v1/internal/users/{id}/partner-link", userId)
                    .header("X-Service-Key", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new PartnerLinkRequest(bookingPartnerId))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Linked bookingPartnerId {} to user {} in auth-service", bookingPartnerId, userId);
        } catch (Exception e) {
            log.warn("Failed to link partner {} for user {} in auth-service: {}", bookingPartnerId, userId, e.getMessage());
        }
    }

    /**
     * Syncs the denormalised partner status to auth-service so the next JWT reflects
     * the updated status without a cross-service call.
     * Called on partner approve, reject, and suspend.
     */
    public void updatePartnerStatus(UUID userId, String status) {
        try {
            restClient.post()
                    .uri("/api/v1/internal/users/{id}/partner-status", userId)
                    .header("X-Service-Key", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new PartnerStatusRequest(status))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Updated bookingPartnerStatus to {} for user {} in auth-service", status, userId);
        } catch (Exception e) {
            log.warn("Failed to update partner status {} for user {} in auth-service: {}", status, userId, e.getMessage());
        }
    }

    @Data
    static class PartnerLinkRequest {
        private final UUID bookingPartnerId;
    }

    @Data
    static class PartnerStatusRequest {
        private final String status;
    }

    /** Deactivates the user account in auth-service (called after partner suspension). */
    public void deactivateUser(UUID userId) {
        try {
            restClient.post()
                    .uri("/api/v1/internal/users/{id}/deactivate", userId)
                    .header("X-Service-Key", serviceKey)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Deactivated user {} in auth-service", userId);
        } catch (Exception e) {
            log.warn("Failed to deactivate user {} in auth-service: {}", userId, e.getMessage());
        }
    }

    public UserSummary getUserSummary(UUID userId) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> body = restClient.get()
                    .uri("/api/v1/internal/users/{id}/summary", userId)
                    .header("X-Service-Key", serviceKey)
                    .retrieve()
                    .body(Map.class);
            if (body == null || body.get("data") == null) return null;
            @SuppressWarnings("unchecked")
            Map<String, String> data = (Map<String, String>) body.get("data");
            return new UserSummary(data.get("fullName"), data.get("email"));
        } catch (Exception e) {
            log.warn("Failed to fetch user summary for {}: {}", userId, e.getMessage());
            return null;
        }
    }

    public void updateFullName(UUID userId, String fullName) {
        try {
            restClient.post()
                    .uri("/api/v1/internal/users/{id}/profile", userId)
                    .header("X-Service-Key", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("fullName", fullName))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Failed to update fullName for user {}: {}", userId, e.getMessage());
            throw new com.explorenext.booking.exception.BookingException(
                    "Failed to update profile name", org.springframework.http.HttpStatus.BAD_GATEWAY);
        }
    }

    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        try {
            restClient.post()
                    .uri("/api/v1/internal/users/{id}/change-password", userId)
                    .header("X-Service-Key", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("currentPassword", currentPassword, "newPassword", newPassword))
                    .retrieve()
                    .toBodilessEntity();
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            throw new com.explorenext.booking.exception.BookingException(
                    "Password change failed: " + e.getStatusCode(), org.springframework.http.HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            throw new com.explorenext.booking.exception.BookingException(
                    "Password change failed", org.springframework.http.HttpStatus.BAD_GATEWAY);
        }
    }

    public record UserSummary(String fullName, String email) {}
}
