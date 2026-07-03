package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.AnalyticsPeriodRequest;
import com.explorenext.booking.dto.response.AnalyticsResponse;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.AnalyticsService;
import com.explorenext.booking.service.PartnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics")
public class AnalyticsController {
    private final AnalyticsService analyticsService;
    private final PartnerService partnerService;

    /**
     * Returns analytics scoped to the caller's role:
     * - ADMIN   → platform-wide totals (partnerId = null)
     * - PARTNER → scoped to this partner's inventories and bookings
     * - USER    → 403 Forbidden
     */
    @GetMapping
    @Operation(summary = "Get analytics (PARTNER: own data; ADMIN: platform-wide)")
    public ResponseEntity<ApiResponse<AnalyticsResponse>> analytics(@ModelAttribute AnalyticsPeriodRequest req) {
        UUID partnerId = null;
        if (SecurityUtils.hasRole("ADMIN")) {
            // partnerId stays null → platform-wide query
        } else if (SecurityUtils.hasRole("PARTNER")) {
            partnerId = partnerService
                    .requirePartnerForInventory(SecurityUtils.currentUserId())
                    .getId();
        } else {
            throw new BookingException("Analytics access requires PARTNER or ADMIN role", HttpStatus.FORBIDDEN);
        }
        return ResponseEntity.ok(ApiResponse.success("Analytics", analyticsService.getAnalytics(req, partnerId)));
    }
}
