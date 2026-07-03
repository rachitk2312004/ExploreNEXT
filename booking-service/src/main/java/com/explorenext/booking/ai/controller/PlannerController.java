package com.explorenext.booking.ai.controller;

import com.explorenext.booking.ai.dto.PlannerSearchRequest;
import com.explorenext.booking.ai.dto.PlannerSearchResponse;
import com.explorenext.booking.ai.service.AiRecommendationService;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/planner")
@RequiredArgsConstructor
@Tag(name = "AI Planner", description = "Cross-vertical search aggregation for trip planning")
public class PlannerController {

    private final AiRecommendationService recommendationService;

    @GetMapping("/search")
    @Operation(summary = "Aggregate accommodations and transport across verticals for trip planning")
    public ResponseEntity<ApiResponse<PlannerSearchResponse>> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) LocalDate checkIn,
            @RequestParam(required = false) LocalDate checkOut,
            @RequestParam(required = false) Integer guests,
            @RequestParam(required = false) BigDecimal maxBudget,
            @RequestParam(required = false) Instant pickupAt,
            @RequestParam(required = false) Instant returnAt,
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) LocalDate travelDate,
            @RequestParam(required = false) Set<PlatformEntityType> includeVerticals,
            @RequestParam(defaultValue = "5") int limitPerVertical) {

        PlannerSearchRequest request = PlannerSearchRequest.builder()
                .city(city)
                .checkIn(checkIn)
                .checkOut(checkOut)
                .guests(guests)
                .maxBudget(maxBudget)
                .pickupAt(pickupAt)
                .returnAt(returnAt)
                .origin(origin)
                .destination(destination)
                .travelDate(travelDate)
                .includeVerticals(includeVerticals == null ? null : new LinkedHashSet<>(includeVerticals))
                .limitPerVertical(limitPerVertical)
                .build();

        return ResponseEntity.ok(ApiResponse.success("Planner results", recommendationService.search(request)));
    }
}
