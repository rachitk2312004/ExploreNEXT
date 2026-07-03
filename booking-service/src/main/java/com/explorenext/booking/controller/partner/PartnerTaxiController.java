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
@Tag(name = "Partner Taxis", description = "Taxi operator, fleet, driver, trip, pricing, dashboard, and review management")
public class PartnerTaxiController {

    private final PartnerAccessService partnerAccess;
    private final TaxiOperatorService operatorService;
    private final VehicleService vehicleService;
    private final DriverService driverService;
    private final TaxiBookingService bookingService;
    private final TaxiDashboardService dashboardService;
    private final TaxiReviewService reviewService;
    private final PropertyImageService imageService;

    private Partner partner() {
        return partnerAccess.requirePartner();
    }

    // ── Operator CRUD ──────────────────────────────────────────────────────────

    @GetMapping("/taxis")
    @Operation(summary = "List the partner's taxi operators")
    public ResponseEntity<ApiResponse<List<TaxiOperatorResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Operators", operatorService.listForPartner(partner())));
    }

    @GetMapping("/taxis/dashboard")
    @Operation(summary = "Taxi dashboard KPIs (trips, revenue, utilization, ratings, ...)")
    public ResponseEntity<ApiResponse<TaxiDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success("Dashboard", dashboardService.dashboard(partner())));
    }

    @GetMapping("/taxis/{id}")
    @Operation(summary = "Get one of the partner's operators")
    public ResponseEntity<ApiResponse<TaxiOperatorResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", operatorService.getForPartner(partner(), id)));
    }

    @PostMapping("/taxis")
    @Operation(summary = "Create a taxi operator (starts as DRAFT)")
    public ResponseEntity<ApiResponse<TaxiOperatorResponse>> create(@Valid @RequestBody TaxiOperatorUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Operator created", operatorService.create(partner(), req)));
    }

    @PutMapping("/taxis/{id}")
    @Operation(summary = "Update a taxi operator")
    public ResponseEntity<ApiResponse<TaxiOperatorResponse>> update(@PathVariable UUID id,
                                                                    @Valid @RequestBody TaxiOperatorUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Operator updated", operatorService.update(partner(), id, req)));
    }

    @DeleteMapping("/taxis/{id}")
    @Operation(summary = "Soft-delete a taxi operator")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        operatorService.delete(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Operator deleted", null));
    }

    @PatchMapping("/taxis/{id}/status")
    @Operation(summary = "Submit for review (PENDING) or withdraw to DRAFT")
    public ResponseEntity<ApiResponse<TaxiOperatorResponse>> status(@PathVariable UUID id,
                                                                    @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                operatorService.partnerUpdateStatus(partner(), id, req.getStatus())));
    }

    // ── Operator images ──────────────────────────────────────────────────────

    @GetMapping("/taxis/{id}/images")
    @Operation(summary = "List operator images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> operatorImages(@PathVariable UUID id) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Images",
                imageService.list(PropertyImageService.OWNER_TAXI_OPERATOR, id)));
    }

    @PostMapping(value = "/taxis/{id}/images", consumes = "multipart/form-data")
    @Operation(summary = "Upload an operator image")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadOperatorImage(@PathVariable UUID id,
                                                                                  @RequestParam("file") MultipartFile file) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded",
                imageService.upload(PropertyImageService.OWNER_TAXI_OPERATOR, id, file)));
    }

    @DeleteMapping("/taxis/{id}/images/{imageId}")
    @Operation(summary = "Delete an operator image")
    public ResponseEntity<ApiResponse<Void>> deleteOperatorImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        operatorService.requireOwned(partner(), id);
        imageService.delete(PropertyImageService.OWNER_TAXI_OPERATOR, id, imageId);
        return ResponseEntity.ok(ApiResponse.success("Image deleted", null));
    }

    @PutMapping("/taxis/{id}/images/{imageId}/thumbnail")
    @Operation(summary = "Set operator thumbnail image")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> operatorThumbnail(@PathVariable UUID id,
                                                                                      @PathVariable UUID imageId) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Thumbnail set",
                imageService.setThumbnail(PropertyImageService.OWNER_TAXI_OPERATOR, id, imageId)));
    }

    // ── Vehicles (fleet) ──────────────────────────────────────────────────────

    @GetMapping("/taxis/{operatorId}/vehicles")
    @Operation(summary = "List an operator's vehicles")
    public ResponseEntity<ApiResponse<List<VehicleResponse>>> vehicles(@PathVariable UUID operatorId) {
        return ResponseEntity.ok(ApiResponse.success("Vehicles", vehicleService.listForOperator(partner(), operatorId)));
    }

    @PostMapping("/taxis/{operatorId}/vehicles")
    @Operation(summary = "Add a vehicle to the fleet")
    public ResponseEntity<ApiResponse<VehicleResponse>> createVehicle(@PathVariable UUID operatorId,
                                                                      @Valid @RequestBody VehicleUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Vehicle created", vehicleService.create(partner(), operatorId, req)));
    }

    @PutMapping("/taxis/{operatorId}/vehicles/{vehicleId}")
    @Operation(summary = "Update a vehicle")
    public ResponseEntity<ApiResponse<VehicleResponse>> updateVehicle(@PathVariable UUID operatorId,
                                                                      @PathVariable UUID vehicleId,
                                                                      @Valid @RequestBody VehicleUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Vehicle updated",
                vehicleService.update(partner(), operatorId, vehicleId, req)));
    }

    @DeleteMapping("/taxis/{operatorId}/vehicles/{vehicleId}")
    @Operation(summary = "Soft-delete a vehicle")
    public ResponseEntity<ApiResponse<Void>> deleteVehicle(@PathVariable UUID operatorId, @PathVariable UUID vehicleId) {
        vehicleService.delete(partner(), operatorId, vehicleId);
        return ResponseEntity.ok(ApiResponse.success("Vehicle deleted", null));
    }

    @GetMapping("/taxis/{operatorId}/vehicles/{vehicleId}/images")
    @Operation(summary = "List vehicle images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> vehicleImages(@PathVariable UUID operatorId,
                                                                                  @PathVariable UUID vehicleId) {
        vehicleService.requireOwned(partner(), operatorId, vehicleId);
        return ResponseEntity.ok(ApiResponse.success("Images",
                imageService.list(PropertyImageService.OWNER_TAXI_VEHICLE, vehicleId)));
    }

    @PostMapping(value = "/taxis/{operatorId}/vehicles/{vehicleId}/images", consumes = "multipart/form-data")
    @Operation(summary = "Upload a vehicle image")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadVehicleImage(@PathVariable UUID operatorId,
                                                                                 @PathVariable UUID vehicleId,
                                                                                 @RequestParam("file") MultipartFile file) {
        vehicleService.requireOwned(partner(), operatorId, vehicleId);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded",
                imageService.upload(PropertyImageService.OWNER_TAXI_VEHICLE, vehicleId, file)));
    }

    @DeleteMapping("/taxis/{operatorId}/vehicles/{vehicleId}/images/{imageId}")
    @Operation(summary = "Delete a vehicle image")
    public ResponseEntity<ApiResponse<Void>> deleteVehicleImage(@PathVariable UUID operatorId,
                                                                @PathVariable UUID vehicleId,
                                                                @PathVariable UUID imageId) {
        vehicleService.requireOwned(partner(), operatorId, vehicleId);
        imageService.delete(PropertyImageService.OWNER_TAXI_VEHICLE, vehicleId, imageId);
        return ResponseEntity.ok(ApiResponse.success("Image deleted", null));
    }

    // ── Drivers ──────────────────────────────────────────────────────────────

    @GetMapping("/taxis/{operatorId}/drivers")
    @Operation(summary = "List an operator's drivers")
    public ResponseEntity<ApiResponse<List<DriverResponse>>> drivers(@PathVariable UUID operatorId) {
        return ResponseEntity.ok(ApiResponse.success("Drivers", driverService.listForOperator(partner(), operatorId)));
    }

    @PostMapping("/taxis/{operatorId}/drivers")
    @Operation(summary = "Add a driver")
    public ResponseEntity<ApiResponse<DriverResponse>> createDriver(@PathVariable UUID operatorId,
                                                                    @Valid @RequestBody DriverUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Driver created", driverService.create(partner(), operatorId, req)));
    }

    @PutMapping("/taxis/{operatorId}/drivers/{driverId}")
    @Operation(summary = "Update a driver")
    public ResponseEntity<ApiResponse<DriverResponse>> updateDriver(@PathVariable UUID operatorId,
                                                                    @PathVariable UUID driverId,
                                                                    @Valid @RequestBody DriverUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Driver updated",
                driverService.update(partner(), operatorId, driverId, req)));
    }

    @PatchMapping("/taxis/{operatorId}/drivers/{driverId}/availability")
    @Operation(summary = "Toggle a driver's availability")
    public ResponseEntity<ApiResponse<DriverResponse>> driverAvailability(@PathVariable UUID operatorId,
                                                                          @PathVariable UUID driverId,
                                                                          @Valid @RequestBody DriverAvailabilityRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Availability updated",
                driverService.setAvailability(partner(), operatorId, driverId, req.isAvailable())));
    }

    @DeleteMapping("/taxis/{operatorId}/drivers/{driverId}")
    @Operation(summary = "Soft-delete a driver")
    public ResponseEntity<ApiResponse<Void>> deleteDriver(@PathVariable UUID operatorId, @PathVariable UUID driverId) {
        driverService.delete(partner(), operatorId, driverId);
        return ResponseEntity.ok(ApiResponse.success("Driver deleted", null));
    }

    // ── Trip management ────────────────────────────────────────────────────────

    @GetMapping("/taxi-bookings")
    @Operation(summary = "List all rides for the partner")
    public ResponseEntity<ApiResponse<PageResponse<TaxiBookingResponse>>> rides(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Rides", bookingService.partnerBookings(partner(), page, size)));
    }

    @GetMapping("/taxi-bookings/{id}")
    @Operation(summary = "Get a single ride")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> ride(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Ride", bookingService.getForPartner(partner(), id)));
    }

    @PostMapping("/taxi-bookings/{id}/accept")
    @Operation(summary = "Accept a ride request")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> accept(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Accepted", bookingService.accept(partner(), id)));
    }

    @PostMapping("/taxi-bookings/{id}/assign")
    @Operation(summary = "Assign a vehicle + driver (conflict-checked)")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> assign(@PathVariable UUID id,
                                                                   @Valid @RequestBody AssignRideRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Driver assigned", bookingService.assign(partner(), id, req)));
    }

    @PostMapping("/taxi-bookings/{id}/arriving")
    @Operation(summary = "Mark the driver as arriving")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> arriving(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Driver arriving", bookingService.markArriving(partner(), id)));
    }

    @PostMapping("/taxi-bookings/{id}/start")
    @Operation(summary = "Start the ride")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> start(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Ride started", bookingService.startRide(partner(), id)));
    }

    @PostMapping("/taxi-bookings/{id}/complete")
    @Operation(summary = "Complete the ride")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> complete(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Ride completed", bookingService.completeRide(partner(), id)));
    }

    @PostMapping("/taxi-bookings/{id}/cancel")
    @Operation(summary = "Cancel a ride as the operator")
    public ResponseEntity<ApiResponse<TaxiBookingResponse>> cancel(@PathVariable UUID id,
                                                                   @RequestBody(required = false) HotelBookingActionRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Cancelled", bookingService.cancelByPartner(partner(), id, reason)));
    }

    // ── Reviews ────────────────────────────────────────────────────────────────

    @GetMapping("/taxis/{id}/reviews")
    @Operation(summary = "List an operator's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }

    @PostMapping("/taxi-reviews/{reviewId}/reply")
    @Operation(summary = "Reply to a guest review (also edits an existing reply)")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> reply(@PathVariable UUID reviewId,
                                                                     @Valid @RequestBody ReviewReplyRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Reply posted",
                reviewService.reply(partner(), reviewId, req.getReply())));
    }

    @DeleteMapping("/taxi-reviews/{reviewId}/reply")
    @Operation(summary = "Delete your reply to a guest review")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> deleteReply(@PathVariable UUID reviewId) {
        return ResponseEntity.ok(ApiResponse.success("Reply deleted", reviewService.deleteReply(partner(), reviewId)));
    }
}
