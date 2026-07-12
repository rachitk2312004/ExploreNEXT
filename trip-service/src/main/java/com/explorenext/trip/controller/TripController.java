package com.explorenext.trip.controller;

import com.explorenext.trip.dto.request.*;
import com.explorenext.trip.dto.response.*;
import com.explorenext.trip.enums.EmergencyLocationType;
import com.explorenext.trip.security.SecurityUtils;
import com.explorenext.trip.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trips")
@RequiredArgsConstructor
@Tag(name = "Trips")
public class TripController {

    private final TripService tripService;
    private final ItineraryEngineService itineraryEngineService;
    private final WeatherIntelligenceService weatherService;
    private final EmergencyService emergencyService;
    private final CloudinaryIdProofService idProofService;

    @PostMapping
    @Operation(summary = "Create a new trip")
    public ResponseEntity<ApiResponse<TripResponse>> create(@Valid @RequestBody CreateTripRequest req) {
        var trip = tripService.create(SecurityUtils.currentUserId(), req);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Trip created", trip));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<TripResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Trips retrieved",
                tripService.list(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<PageResponse<TripResponse>>> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Trip history",
                tripService.history(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/shared/{token}")
    public ResponseEntity<ApiResponse<TripDetailResponse>> shared(@PathVariable String token) {
        return ResponseEntity.ok(ApiResponse.success("Shared trip", tripService.getByShareToken(token)));
    }

    @GetMapping("/{tripId}")
    public ResponseEntity<ApiResponse<TripDetailResponse>> detail(@PathVariable UUID tripId) {
        return ResponseEntity.ok(ApiResponse.success("Trip details",
                tripService.getDetail(tripId, SecurityUtils.currentUserId())));
    }

    @PutMapping("/{tripId}")
    public ResponseEntity<ApiResponse<TripResponse>> update(
            @PathVariable UUID tripId, @Valid @RequestBody CreateTripRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Trip updated",
                tripService.update(tripId, SecurityUtils.currentUserId(), req)));
    }

    @DeleteMapping("/{tripId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID tripId) {
        tripService.delete(tripId, SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Trip deleted", null));
    }

    @PostMapping("/{tripId}/duplicate")
    public ResponseEntity<ApiResponse<TripResponse>> duplicate(@PathVariable UUID tripId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Trip duplicated",
                tripService.duplicate(tripId, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{tripId}/members")
    public ResponseEntity<ApiResponse<TripDetailResponse.MemberSummary>> addMember(
            @PathVariable UUID tripId, @Valid @RequestBody AddTripMemberRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Member added",
                tripService.addMember(tripId, SecurityUtils.currentUserId(), req)));
    }

    @DeleteMapping("/{tripId}/members/{memberId}")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable UUID tripId, @PathVariable UUID memberId) {
        tripService.removeMember(tripId, SecurityUtils.currentUserId(), memberId);
        return ResponseEntity.ok(ApiResponse.success("Member removed", null));
    }

    @PutMapping("/{tripId}/transport")
    public ResponseEntity<ApiResponse<Void>> transport(
            @PathVariable UUID tripId, @Valid @RequestBody TripTransportRequest req) {
        tripService.setTransport(tripId, SecurityUtils.currentUserId(), req);
        return ResponseEntity.ok(ApiResponse.success("Transport updated", null));
    }

    @PostMapping("/{tripId}/itinerary/generate")
    @PreAuthorize("hasRole('SUBSCRIBED_USER')")
    public ResponseEntity<ApiResponse<ItineraryResponse>> generateItinerary(
            @PathVariable UUID tripId,
            @Valid @RequestBody(required = false) GenerateItineraryRequest req) {
        if (req == null) {
            req = new GenerateItineraryRequest();
        }
        return ResponseEntity.ok(ApiResponse.success("Itinerary generated",
                itineraryEngineService.generate(tripId, SecurityUtils.currentUserId(), req)));
    }

    @GetMapping("/{tripId}/itinerary")
    public ResponseEntity<ApiResponse<ItineraryResponse>> itinerary(@PathVariable UUID tripId) {
        return ResponseEntity.ok(ApiResponse.success("Itinerary",
                itineraryEngineService.getItinerary(tripId, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{tripId}/itinerary/places")
    public ResponseEntity<ApiResponse<ItineraryResponse>> addItineraryPlace(
            @PathVariable UUID tripId, @Valid @RequestBody AddItineraryPlaceRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Stop added",
                itineraryEngineService.addPlace(tripId, SecurityUtils.currentUserId(), req)));
    }

    @DeleteMapping("/{tripId}/itinerary/places/{placeId}")
    public ResponseEntity<ApiResponse<ItineraryResponse>> removeItineraryPlace(
            @PathVariable UUID tripId, @PathVariable UUID placeId) {
        return ResponseEntity.ok(ApiResponse.success("Stop removed",
                itineraryEngineService.removePlace(tripId, placeId, SecurityUtils.currentUserId())));
    }

    @GetMapping("/{tripId}/budget")
    public ResponseEntity<ApiResponse<BudgetAnalysisResponse>> budget(@PathVariable UUID tripId) {
        return ResponseEntity.ok(ApiResponse.success("Budget analysis",
                tripService.getBudget(tripId, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{tripId}/budget/recalculate")
    @PreAuthorize("hasRole('SUBSCRIBED_USER')")
    public ResponseEntity<ApiResponse<BudgetAnalysisResponse>> recalculateBudget(@PathVariable UUID tripId) {
        return ResponseEntity.ok(ApiResponse.success("Budget recalculated",
                tripService.recalculateBudget(tripId, SecurityUtils.currentUserId())));
    }

    @GetMapping("/{tripId}/weather")
    public ResponseEntity<ApiResponse<List<WeatherResponse>>> weather(@PathVariable UUID tripId) {
        return ResponseEntity.ok(ApiResponse.success("Weather forecast",
                weatherService.getForecast(tripId, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{tripId}/weather/refresh")
    public ResponseEntity<ApiResponse<List<WeatherResponse>>> refreshWeather(@PathVariable UUID tripId) {
        return ResponseEntity.ok(ApiResponse.success("Weather refreshed",
                weatherService.refresh(tripId, SecurityUtils.currentUserId())));
    }

    @GetMapping("/{tripId}/emergency")
    @PreAuthorize("hasRole('SUBSCRIBED_USER')")
    public ResponseEntity<ApiResponse<EmergencySearchResponse>> emergency(
            @PathVariable UUID tripId,
            @RequestParam EmergencyLocationType type) {
        return ResponseEntity.ok(ApiResponse.success("Emergency locations",
                emergencyService.findNearby(tripId, SecurityUtils.currentUserId(), type)));
    }

    @GetMapping("/{tripId}/emergency/helplines")
    @PreAuthorize("hasRole('SUBSCRIBED_USER')")
    public ResponseEntity<ApiResponse<List<EmergencyHelplineResponse>>> emergencyHelplines(
            @PathVariable UUID tripId) {
        return ResponseEntity.ok(ApiResponse.success("Official emergency helplines",
                emergencyService.helplines(tripId, SecurityUtils.currentUserId())));
    }

    @PostMapping(value = "/{tripId}/members/{memberId}/id-proof", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<String>> uploadIdProof(
            @PathVariable UUID tripId,
            @PathVariable UUID memberId,
            @RequestParam MultipartFile file) {
        String url = idProofService.upload(tripId, memberId, SecurityUtils.currentUserId(), file);
        return ResponseEntity.ok(ApiResponse.success("ID proof uploaded", url));
    }
}
