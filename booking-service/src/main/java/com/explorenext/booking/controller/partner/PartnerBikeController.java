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
@Tag(name = "Partner Bikes", description = "Bike rental operator, fleet, bookings, dashboard")
public class PartnerBikeController {

    private final PartnerAccessService partnerAccess;
    private final BikeOperatorService operatorService;
    private final BikeFleetService fleetService;
    private final BikeBookingService bookingService;
    private final BikeDashboardService dashboardService;
    private final BikeReviewService reviewService;
    private final PropertyImageService imageService;

    private Partner partner() { return partnerAccess.requirePartner(); }

    @GetMapping("/bikes")
    public ResponseEntity<ApiResponse<List<BikeOperatorResponse>>> listOperators() {
        return ResponseEntity.ok(ApiResponse.success("Operators", operatorService.listForPartner(partner())));
    }

    @GetMapping("/bikes/dashboard")
    public ResponseEntity<ApiResponse<BikeDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success("Dashboard", dashboardService.dashboard(partner())));
    }

    @GetMapping("/bikes/{id}")
    public ResponseEntity<ApiResponse<BikeOperatorResponse>> getOperator(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", operatorService.getForPartner(partner(), id)));
    }

    @PostMapping("/bikes")
    public ResponseEntity<ApiResponse<BikeOperatorResponse>> createOperator(@Valid @RequestBody BikeOperatorUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Created", operatorService.create(partner(), req)));
    }

    @PutMapping("/bikes/{id}")
    public ResponseEntity<ApiResponse<BikeOperatorResponse>> updateOperator(@PathVariable UUID id, @Valid @RequestBody BikeOperatorUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Updated", operatorService.update(partner(), id, req)));
    }

    @DeleteMapping("/bikes/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteOperator(@PathVariable UUID id) {
        operatorService.delete(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @PatchMapping("/bikes/{id}/status")
    public ResponseEntity<ApiResponse<BikeOperatorResponse>> operatorStatus(@PathVariable UUID id, @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status", operatorService.partnerUpdateStatus(partner(), id, req.getStatus())));
    }

    @GetMapping("/bikes/{id}/images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> operatorImages(@PathVariable UUID id) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Images", imageService.list(PropertyImageService.OWNER_BIKE_OPERATOR, id)));
    }

    @PostMapping(value = "/bikes/{id}/images", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadOperatorImage(@PathVariable UUID id, @RequestParam("file") MultipartFile file) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Uploaded", imageService.upload(PropertyImageService.OWNER_BIKE_OPERATOR, id, file)));
    }

    @DeleteMapping("/bikes/{id}/images/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteOperatorImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        operatorService.requireOwned(partner(), id);
        imageService.delete(PropertyImageService.OWNER_BIKE_OPERATOR, id, imageId);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @GetMapping("/bikes/{operatorId}/fleet")
    public ResponseEntity<ApiResponse<List<BikeResponse>>> fleet(@PathVariable UUID operatorId) {
        return ResponseEntity.ok(ApiResponse.success("Fleet", fleetService.listForOperator(partner(), operatorId)));
    }

    @PostMapping("/bikes/{operatorId}/fleet")
    public ResponseEntity<ApiResponse<BikeResponse>> createBike(@PathVariable UUID operatorId, @Valid @RequestBody BikeUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Bike added", fleetService.create(partner(), operatorId, req)));
    }

    @PutMapping("/bikes/{operatorId}/fleet/{bikeId}")
    public ResponseEntity<ApiResponse<BikeResponse>> updateBike(@PathVariable UUID operatorId, @PathVariable UUID bikeId, @Valid @RequestBody BikeUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Bike updated", fleetService.update(partner(), operatorId, bikeId, req)));
    }

    @DeleteMapping("/bikes/{operatorId}/fleet/{bikeId}")
    public ResponseEntity<ApiResponse<Void>> deleteBike(@PathVariable UUID operatorId, @PathVariable UUID bikeId) {
        fleetService.delete(partner(), operatorId, bikeId);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @PostMapping(value = "/bikes/{operatorId}/fleet/{bikeId}/images", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadBikeImage(@PathVariable UUID operatorId, @PathVariable UUID bikeId, @RequestParam("file") MultipartFile file) {
        fleetService.requireBike(partner(), operatorId, bikeId);
        return ResponseEntity.ok(ApiResponse.success("Uploaded", imageService.upload(PropertyImageService.OWNER_BIKE, bikeId, file)));
    }

    @GetMapping("/bike-bookings")
    public ResponseEntity<ApiResponse<PageResponse<BikeBookingResponse>>> bookings(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.partnerBookings(partner(), page, size)));
    }

    @PostMapping("/bike-bookings/{id}/pickup")
    @Operation(summary = "Record pickup inspection")
    public ResponseEntity<ApiResponse<BikeBookingResponse>> pickup(@PathVariable UUID id,
                                                                   @RequestBody(required = false) InspectionRequest insp) {
        return ResponseEntity.ok(ApiResponse.success("Picked up", bookingService.pickup(partner(), id, insp)));
    }

    @PostMapping("/bike-bookings/{id}/return")
    @Operation(summary = "Complete return with inspection")
    public ResponseEntity<ApiResponse<BikeBookingResponse>> completeReturn(@PathVariable UUID id,
                                                                             @RequestBody(required = false) BikeReturnRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Returned", bookingService.completeReturn(partner(), id, req)));
    }

    @GetMapping("/bikes/{operatorId}/reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID operatorId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        operatorService.requireOwned(partner(), operatorId);
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(operatorId, page, size)));
    }

    @PostMapping("/bike-reviews/{reviewId}/reply")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> reply(@PathVariable UUID reviewId, @RequestBody String reply) {
        return ResponseEntity.ok(ApiResponse.success("Reply posted", reviewService.reply(partner(), reviewId, reply)));
    }
}
