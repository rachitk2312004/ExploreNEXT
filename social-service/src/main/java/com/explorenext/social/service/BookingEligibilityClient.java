package com.explorenext.social.service;

import com.explorenext.social.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class BookingEligibilityClient {
    private final WebClient bookingWebClient;
    private final AppProperties props;

    public boolean hasCompletedBooking(UUID userId, UUID bookingId) {
        if (props.getBookingService().isEligibilityStub()) {
            return bookingId != null;
        }
        if (bookingId == null) {
            return false;
        }
        try {
            Boolean eligible = bookingWebClient.get()
                    .uri("/api/v1/bookings/{id}/eligibility", bookingId)
                    .header("X-User-Id", userId.toString())
                    .header("X-Service-Key", props.getBookingService().getInternalServiceKey())
                    .retrieve()
                    .bodyToMono(Boolean.class)
                    .block();
            return Boolean.TRUE.equals(eligible);
        } catch (Exception e) {
            log.warn("Booking eligibility check failed, denying: {}", e.getMessage());
            return false;
        }
    }
}
