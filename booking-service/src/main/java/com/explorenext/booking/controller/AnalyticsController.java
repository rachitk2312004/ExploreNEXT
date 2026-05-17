package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.AnalyticsPeriodRequest;
import com.explorenext.booking.dto.response.AnalyticsResponse;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.service.AnalyticsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics")
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    @GetMapping
    public ResponseEntity<ApiResponse<AnalyticsResponse>> analytics(@ModelAttribute AnalyticsPeriodRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Analytics", analyticsService.getAnalytics(req)));
    }
}
