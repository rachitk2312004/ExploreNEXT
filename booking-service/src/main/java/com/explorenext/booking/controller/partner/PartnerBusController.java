package com.explorenext.booking.controller.partner;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.security.PartnerAccessService;
import com.explorenext.booking.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/partner")
@RequiredArgsConstructor
@Tag(name = "Partner Buses", description = "Bus operator, fleet, routes, trips, bookings, dashboard")
public class PartnerBusController {

    private final PartnerAccessService partnerAccess;
    private final BusOperatorService operatorService;
    private final BusFleetService fleetService;
    private final BusRouteService routeService;
    private final BusTripService tripService;
    private final BusBookingService bookingService;
    private final BusDashboardService dashboardService;
    private final BusReviewService reviewService;
    private final PropertyImageService imageService;

    private Partner partner() { return partnerAccess.requirePartner(); }

    @GetMapping("/buses")
    public ResponseEntity<ApiResponse<List<BusOperatorResponse>>> listOperators() {
        return ResponseEntity.ok(ApiResponse.success("Operators", operatorService.listForPartner(partner())));
    }

    @GetMapping("/buses/dashboard")
    public ResponseEntity<ApiResponse<BusDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success("Dashboard", dashboardService.dashboard(partner())));
    }

    @GetMapping("/buses/{id}")
    public ResponseEntity<ApiResponse<BusOperatorResponse>> getOperator(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", operatorService.getForPartner(partner(), id)));
    }

    @PostMapping("/buses")
    public ResponseEntity<ApiResponse<BusOperatorResponse>> createOperator(@Valid @RequestBody BusOperatorUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Created", operatorService.create(partner(), req)));
    }

    @PutMapping("/buses/{id}")
    public ResponseEntity<ApiResponse<BusOperatorResponse>> updateOperator(@PathVariable UUID id, @Valid @RequestBody BusOperatorUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Updated", operatorService.update(partner(), id, req)));
    }

    @DeleteMapping("/buses/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteOperator(@PathVariable UUID id) {
        operatorService.delete(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @PatchMapping("/buses/{id}/status")
    public ResponseEntity<ApiResponse<BusOperatorResponse>> operatorStatus(@PathVariable UUID id, @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status", operatorService.partnerUpdateStatus(partner(), id, req.getStatus())));
    }

    @GetMapping("/buses/{id}/images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> operatorImages(@PathVariable UUID id) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Images", imageService.list(PropertyImageService.OWNER_BUS_OPERATOR, id)));
    }

    @PostMapping(value = "/buses/{id}/images", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadOperatorImage(@PathVariable UUID id, @RequestParam("file") MultipartFile file) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Uploaded", imageService.upload(PropertyImageService.OWNER_BUS_OPERATOR, id, file)));
    }

    @DeleteMapping("/buses/{id}/images/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteOperatorImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        operatorService.requireOwned(partner(), id);
        imageService.delete(PropertyImageService.OWNER_BUS_OPERATOR, id, imageId);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @GetMapping("/buses/{operatorId}/fleet")
    public ResponseEntity<ApiResponse<List<BusResponse>>> fleet(@PathVariable UUID operatorId) {
        return ResponseEntity.ok(ApiResponse.success("Fleet", fleetService.listForOperator(partner(), operatorId)));
    }

    @PostMapping("/buses/{operatorId}/fleet")
    public ResponseEntity<ApiResponse<BusResponse>> createBus(@PathVariable UUID operatorId, @Valid @RequestBody BusUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Bus added", fleetService.create(partner(), operatorId, req)));
    }

    @PutMapping("/buses/{operatorId}/fleet/{busId}")
    public ResponseEntity<ApiResponse<BusResponse>> updateBus(@PathVariable UUID operatorId, @PathVariable UUID busId, @Valid @RequestBody BusUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Bus updated", fleetService.update(partner(), operatorId, busId, req)));
    }

    @DeleteMapping("/buses/{operatorId}/fleet/{busId}")
    public ResponseEntity<ApiResponse<Void>> deleteBus(@PathVariable UUID operatorId, @PathVariable UUID busId) {
        fleetService.delete(partner(), operatorId, busId);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @PostMapping(value = "/buses/{operatorId}/fleet/{busId}/images", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadBusImage(@PathVariable UUID operatorId, @PathVariable UUID busId, @RequestParam("file") MultipartFile file) {
        fleetService.requireBus(partner(), operatorId, busId);
        return ResponseEntity.ok(ApiResponse.success("Uploaded", imageService.upload(PropertyImageService.OWNER_BUS, busId, file)));
    }

    @DeleteMapping("/buses/{operatorId}/fleet/{busId}/images/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteBusImage(
            @PathVariable UUID operatorId, @PathVariable UUID busId, @PathVariable UUID imageId) {
        fleetService.requireBus(partner(), operatorId, busId);
        imageService.delete(PropertyImageService.OWNER_BUS, busId, imageId);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @GetMapping("/buses/{operatorId}/routes")
    public ResponseEntity<ApiResponse<List<BusRouteResponse>>> routes(@PathVariable UUID operatorId) {
        return ResponseEntity.ok(ApiResponse.success("Routes", routeService.listForOperator(partner(), operatorId)));
    }

    @PostMapping("/buses/{operatorId}/routes")
    public ResponseEntity<ApiResponse<BusRouteResponse>> createRoute(@PathVariable UUID operatorId, @Valid @RequestBody BusRouteUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Route created", routeService.create(partner(), operatorId, req)));
    }

    @PutMapping("/buses/{operatorId}/routes/{routeId}")
    public ResponseEntity<ApiResponse<BusRouteResponse>> updateRoute(@PathVariable UUID operatorId, @PathVariable UUID routeId, @Valid @RequestBody BusRouteUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Route updated", routeService.update(partner(), operatorId, routeId, req)));
    }

    @DeleteMapping("/buses/{operatorId}/routes/{routeId}")
    public ResponseEntity<ApiResponse<Void>> deleteRoute(@PathVariable UUID operatorId, @PathVariable UUID routeId) {
        routeService.delete(partner(), operatorId, routeId);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @GetMapping("/buses/{operatorId}/trips")
    public ResponseEntity<ApiResponse<List<BusTripResponse>>> trips(@PathVariable UUID operatorId) {
        return ResponseEntity.ok(ApiResponse.success("Trips", tripService.listForOperator(partner(), operatorId)));
    }

    @PostMapping("/buses/{operatorId}/trips")
    public ResponseEntity<ApiResponse<List<BusTripResponse>>> createTrips(@PathVariable UUID operatorId, @Valid @RequestBody BusTripUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Trips created", tripService.create(partner(), operatorId, req)));
    }

    @PostMapping("/buses/{operatorId}/trips/{tripId}/cancel")
    public ResponseEntity<ApiResponse<BusTripCancellationResponse>> cancelTrip(
            @PathVariable UUID operatorId, @PathVariable UUID tripId) {
        BusTripCancellationResponse result = tripService.cancel(partner(), operatorId, tripId);
        return ResponseEntity.ok(ApiResponse.success(result.getMessage(), result));
    }

    @GetMapping("/bus-bookings")
    public ResponseEntity<ApiResponse<PageResponse<BusBookingResponse>>> bookings(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.partnerBookings(partner(), page, size)));
    }

    @PostMapping("/bus-bookings/{id}/board")
    public ResponseEntity<ApiResponse<BusBookingResponse>> board(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Boarded", bookingService.markBoarded(partner(), id)));
    }

    @PostMapping("/bus-bookings/{id}/complete")
    public ResponseEntity<ApiResponse<BusBookingResponse>> complete(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Completed", bookingService.markCompleted(partner(), id)));
    }

    @GetMapping("/buses/{operatorId}/reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID operatorId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        operatorService.requireOwned(partner(), operatorId);
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(operatorId, page, size)));
    }

    @PostMapping("/bus-reviews/{reviewId}/reply")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> reply(@PathVariable UUID reviewId, @RequestBody String reply) {
        return ResponseEntity.ok(ApiResponse.success("Reply posted", reviewService.reply(partner(), reviewId, reply)));
    }
}
