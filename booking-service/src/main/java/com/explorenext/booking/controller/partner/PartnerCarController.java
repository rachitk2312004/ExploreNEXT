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
@Tag(name = "Partner Cars", description = "Car rental operator, fleet, bookings, dashboard")
public class PartnerCarController {

    private final PartnerAccessService partnerAccess;
    private final CarOperatorService operatorService;
    private final CarFleetService fleetService;
    private final CarBookingService bookingService;
    private final CarDashboardService dashboardService;
    private final CarReviewService reviewService;
    private final PropertyImageService imageService;

    private Partner partner() { return partnerAccess.requirePartner(); }

    @GetMapping("/cars")
    public ResponseEntity<ApiResponse<List<CarOperatorResponse>>> listOperators() {
        return ResponseEntity.ok(ApiResponse.success("Operators", operatorService.listForPartner(partner())));
    }

    @GetMapping("/cars/dashboard")
    public ResponseEntity<ApiResponse<CarDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success("Dashboard", dashboardService.dashboard(partner())));
    }

    @GetMapping("/cars/{id}")
    public ResponseEntity<ApiResponse<CarOperatorResponse>> getOperator(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Operator", operatorService.getForPartner(partner(), id)));
    }

    @PostMapping("/cars")
    public ResponseEntity<ApiResponse<CarOperatorResponse>> createOperator(@Valid @RequestBody CarOperatorUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Created", operatorService.create(partner(), req)));
    }

    @PutMapping("/cars/{id}")
    public ResponseEntity<ApiResponse<CarOperatorResponse>> updateOperator(@PathVariable UUID id, @Valid @RequestBody CarOperatorUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Updated", operatorService.update(partner(), id, req)));
    }

    @DeleteMapping("/cars/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteOperator(@PathVariable UUID id) {
        operatorService.delete(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @PatchMapping("/cars/{id}/status")
    public ResponseEntity<ApiResponse<CarOperatorResponse>> operatorStatus(@PathVariable UUID id, @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status", operatorService.partnerUpdateStatus(partner(), id, req.getStatus())));
    }

    @GetMapping("/cars/{id}/images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> operatorImages(@PathVariable UUID id) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Images", imageService.list(PropertyImageService.OWNER_CAR_OPERATOR, id)));
    }

    @PostMapping(value = "/cars/{id}/images", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadOperatorImage(@PathVariable UUID id, @RequestParam("file") MultipartFile file) {
        operatorService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Uploaded", imageService.upload(PropertyImageService.OWNER_CAR_OPERATOR, id, file)));
    }

    @DeleteMapping("/cars/{id}/images/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteOperatorImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        operatorService.requireOwned(partner(), id);
        imageService.delete(PropertyImageService.OWNER_CAR_OPERATOR, id, imageId);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @GetMapping("/cars/{operatorId}/fleet")
    public ResponseEntity<ApiResponse<List<CarResponse>>> fleet(@PathVariable UUID operatorId) {
        return ResponseEntity.ok(ApiResponse.success("Fleet", fleetService.listForOperator(partner(), operatorId)));
    }

    @PostMapping("/cars/{operatorId}/fleet")
    public ResponseEntity<ApiResponse<CarResponse>> createCar(@PathVariable UUID operatorId, @Valid @RequestBody CarUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Car added", fleetService.create(partner(), operatorId, req)));
    }

    @PutMapping("/cars/{operatorId}/fleet/{carId}")
    public ResponseEntity<ApiResponse<CarResponse>> updateCar(@PathVariable UUID operatorId, @PathVariable UUID carId, @Valid @RequestBody CarUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Car updated", fleetService.update(partner(), operatorId, carId, req)));
    }

    @DeleteMapping("/cars/{operatorId}/fleet/{carId}")
    public ResponseEntity<ApiResponse<Void>> deleteCar(@PathVariable UUID operatorId, @PathVariable UUID carId) {
        fleetService.delete(partner(), operatorId, carId);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }

    @PostMapping(value = "/cars/{operatorId}/fleet/{carId}/images", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadCarImage(@PathVariable UUID operatorId, @PathVariable UUID carId, @RequestParam("file") MultipartFile file) {
        fleetService.requireCar(partner(), operatorId, carId);
        return ResponseEntity.ok(ApiResponse.success("Uploaded", imageService.upload(PropertyImageService.OWNER_CAR, carId, file)));
    }

    @GetMapping("/car-bookings")
    public ResponseEntity<ApiResponse<PageResponse<CarBookingResponse>>> bookings(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.partnerBookings(partner(), page, size)));
    }

    @PostMapping("/car-bookings/{id}/pickup")
    @Operation(summary = "Record pickup inspection")
    public ResponseEntity<ApiResponse<CarBookingResponse>> pickup(@PathVariable UUID id,
                                                                  @RequestBody(required = false) InspectionRequest insp) {
        return ResponseEntity.ok(ApiResponse.success("Picked up", bookingService.pickup(partner(), id, insp)));
    }

    @PostMapping("/car-bookings/{id}/return")
    @Operation(summary = "Complete return with inspection")
    public ResponseEntity<ApiResponse<CarBookingResponse>> completeReturn(@PathVariable UUID id,
                                                                          @RequestBody(required = false) CarReturnRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Returned", bookingService.completeReturn(partner(), id, req)));
    }

    @GetMapping("/cars/{operatorId}/reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID operatorId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        operatorService.requireOwned(partner(), operatorId);
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(operatorId, page, size)));
    }

    @PostMapping("/car-reviews/{reviewId}/reply")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> reply(@PathVariable UUID reviewId, @RequestBody String reply) {
        return ResponseEntity.ok(ApiResponse.success("Reply posted", reviewService.reply(partner(), reviewId, reply)));
    }
}
