package com.explorenext.booking.controller;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.BookingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Tag(name = "Bookings")
public class BookingController {
    private final BookingService bookingService;
    private final AppProperties appProperties;

    @PostMapping("/check-availability")
    public ResponseEntity<ApiResponse<AvailabilityCheckResponse>> checkAvailability(
            @Valid @RequestBody ReserveBookingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Availability", bookingService.checkAvailability(req)));
    }

    @PostMapping("/reserve")
    public ResponseEntity<ApiResponse<BookingResponse>> reserve(@Valid @RequestBody ReserveBookingRequest req) {
        var response = bookingService.reserve(req, SecurityUtils.currentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Booking reserved", response));
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<ApiResponse<BookingResponse>> confirm(
            @PathVariable UUID id,
            @Valid @RequestBody ConfirmBookingRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Booking confirmed",
                bookingService.confirm(id, req, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<BookingResponse>> cancel(
            @PathVariable UUID id,
            @RequestBody(required = false) CancelBookingRequest req) {
        CancelBookingRequest body = req != null ? req : new CancelBookingRequest();
        return ResponseEntity.ok(ApiResponse.success("Booking cancelled",
                bookingService.cancel(id, body, SecurityUtils.currentUserId())));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<PageResponse<BookingResponse>>> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Booking history",
                bookingService.history(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BookingResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Booking",
                bookingService.getById(id, SecurityUtils.currentUserId())));
    }

    /**
     * Internal eligibility check for verified reviews (social-service).
     * Requires {@code X-User-Id} and {@code X-Service-Key} matching app.internal-service-key.
     */
    @GetMapping("/{id}/eligibility")
    public ResponseEntity<Boolean> checkEligibility(
            @PathVariable UUID id,
            @RequestHeader("X-User-Id") String userIdHeader,
            @RequestHeader(value = "X-Service-Key", required = false) String serviceKey) {
        if (!com.explorenext.booking.security.SecureSecretEquals.matches(
                appProperties.getInternalServiceKey(), serviceKey)) {
            throw new BookingException("Invalid service key", HttpStatus.FORBIDDEN);
        }
        UUID userId = UUID.fromString(userIdHeader);
        return ResponseEntity.ok(bookingService.isEligibleForVerifiedReview(id, userId));
    }
}
