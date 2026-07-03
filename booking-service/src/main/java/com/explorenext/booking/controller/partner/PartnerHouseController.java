package com.explorenext.booking.controller.partner;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.House;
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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/partner")
@RequiredArgsConstructor
@Tag(name = "Partner Houses", description = "House/homestay management, images, availability, bookings, dashboard, and reviews")
public class PartnerHouseController {

    private final PartnerAccessService partnerAccess;
    private final HouseService houseService;
    private final PropertyImageService imageService;
    private final HouseAvailabilityService availabilityService;
    private final HouseBookingService bookingService;
    private final HouseDashboardService dashboardService;
    private final HouseReviewService reviewService;

    private Partner partner() {
        return partnerAccess.requirePartner();
    }

    // ── House CRUD ────────────────────────────────────────────────────────────

    @GetMapping("/houses")
    @Operation(summary = "List the partner's houses")
    public ResponseEntity<ApiResponse<List<HouseResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Houses", houseService.listForPartner(partner())));
    }

    @GetMapping("/houses/dashboard")
    @Operation(summary = "House dashboard KPIs (occupancy, revenue, cleaning schedule, ...)")
    public ResponseEntity<ApiResponse<HouseDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success("Dashboard", dashboardService.dashboard(partner())));
    }

    @GetMapping("/houses/{id}")
    @Operation(summary = "Get one of the partner's houses")
    public ResponseEntity<ApiResponse<HouseResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("House", houseService.getForPartner(partner(), id)));
    }

    @PostMapping("/houses")
    @Operation(summary = "Create a house (starts as DRAFT)")
    public ResponseEntity<ApiResponse<HouseResponse>> create(@Valid @RequestBody HouseUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("House created", houseService.create(partner(), req)));
    }

    @PutMapping("/houses/{id}")
    @Operation(summary = "Update a house")
    public ResponseEntity<ApiResponse<HouseResponse>> update(@PathVariable UUID id,
                                                             @Valid @RequestBody HouseUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("House updated", houseService.update(partner(), id, req)));
    }

    @DeleteMapping("/houses/{id}")
    @Operation(summary = "Soft-delete a house")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        houseService.delete(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("House deleted", null));
    }

    @PatchMapping("/houses/{id}/status")
    @Operation(summary = "Submit for review (PENDING) or withdraw to DRAFT")
    public ResponseEntity<ApiResponse<HouseResponse>> status(@PathVariable UUID id,
                                                             @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                houseService.partnerUpdateStatus(partner(), id, req.getStatus())));
    }

    // ── House images ────────────────────────────────────────────────────────

    @GetMapping("/houses/{id}/images")
    @Operation(summary = "List house images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> images(@PathVariable UUID id) {
        houseService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Images",
                imageService.list(PropertyImageService.OWNER_HOUSE, id)));
    }

    @PostMapping(value = "/houses/{id}/images", consumes = "multipart/form-data")
    @Operation(summary = "Upload a house image")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadImage(@PathVariable UUID id,
                                                                          @RequestParam("file") MultipartFile file) {
        houseService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded",
                imageService.upload(PropertyImageService.OWNER_HOUSE, id, file)));
    }

    @DeleteMapping("/houses/{id}/images/{imageId}")
    @Operation(summary = "Delete a house image")
    public ResponseEntity<ApiResponse<Void>> deleteImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        houseService.requireOwned(partner(), id);
        imageService.delete(PropertyImageService.OWNER_HOUSE, id, imageId);
        return ResponseEntity.ok(ApiResponse.success("Image deleted", null));
    }

    @PutMapping("/houses/{id}/images/reorder")
    @Operation(summary = "Reorder house images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> reorderImages(@PathVariable UUID id,
                                                                                  @Valid @RequestBody ImageReorderRequest req) {
        houseService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Reordered",
                imageService.reorder(PropertyImageService.OWNER_HOUSE, id, req.getOrderedImageIds())));
    }

    @PutMapping("/houses/{id}/images/{imageId}/thumbnail")
    @Operation(summary = "Set house thumbnail image")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> thumbnail(@PathVariable UUID id,
                                                                              @PathVariable UUID imageId) {
        houseService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Thumbnail set",
                imageService.setThumbnail(PropertyImageService.OWNER_HOUSE, id, imageId)));
    }

    // ── Availability ───────────────────────────────────────────────────────────

    @GetMapping("/houses/{id}/availability")
    @Operation(summary = "House availability calendar")
    public ResponseEntity<ApiResponse<HouseCalendarResponse>> availability(
            @PathVariable UUID id,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        House house = houseService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Availability",
                availabilityService.buildCalendar(house, from, to)));
    }

    @PostMapping("/houses/{id}/availability/block")
    @Operation(summary = "Block / mark cleaning or maintenance for a house date range")
    public ResponseEntity<ApiResponse<HouseCalendarResponse>> block(@PathVariable UUID id,
                                                                    @Valid @RequestBody HouseBlockDatesRequest req) {
        House house = houseService.requireOwned(partner(), id);
        availabilityService.block(house, req.getFrom(), req.getTo(), req.getReason(),
                req.isMaintenance(), req.isCleaning());
        return ResponseEntity.ok(ApiResponse.success("Dates blocked",
                availabilityService.buildCalendar(house, req.getFrom(), req.getTo())));
    }

    @PostMapping("/houses/{id}/availability/reopen")
    @Operation(summary = "Reopen previously blocked house dates")
    public ResponseEntity<ApiResponse<HouseCalendarResponse>> reopen(@PathVariable UUID id,
                                                                     @Valid @RequestBody HouseBlockDatesRequest req) {
        House house = houseService.requireOwned(partner(), id);
        availabilityService.reopen(house, req.getFrom(), req.getTo());
        return ResponseEntity.ok(ApiResponse.success("Dates reopened",
                availabilityService.buildCalendar(house, req.getFrom(), req.getTo())));
    }

    // ── Bookings (partner side) ──────────────────────────────────────────────

    @GetMapping("/house-bookings")
    @Operation(summary = "List all house bookings for the partner")
    public ResponseEntity<ApiResponse<PageResponse<HouseBookingResponse>>> bookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.partnerBookings(partner(), page, size)));
    }

    @GetMapping("/houses/{id}/bookings")
    @Operation(summary = "List bookings for a specific house")
    public ResponseEntity<ApiResponse<PageResponse<HouseBookingResponse>>> houseBookings(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        houseService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.houseBookings(id, page, size)));
    }

    @PostMapping("/house-bookings/{bookingId}/confirm")
    @Operation(summary = "Confirm a pending booking")
    public ResponseEntity<ApiResponse<HouseBookingResponse>> confirm(@PathVariable UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Confirmed", bookingService.partnerConfirm(partner(), bookingId)));
    }

    @PostMapping("/house-bookings/{bookingId}/cancel")
    @Operation(summary = "Cancel a booking as the host")
    public ResponseEntity<ApiResponse<HouseBookingResponse>> cancel(@PathVariable UUID bookingId,
                                                                    @RequestBody(required = false) HotelBookingActionRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Cancelled", bookingService.cancelByPartner(partner(), bookingId, reason)));
    }

    @PostMapping("/house-bookings/{bookingId}/check-in")
    @Operation(summary = "Mark a booking as checked in")
    public ResponseEntity<ApiResponse<HouseBookingResponse>> checkIn(@PathVariable UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Checked in", bookingService.checkIn(partner(), bookingId)));
    }

    @PostMapping("/house-bookings/{bookingId}/check-out")
    @Operation(summary = "Mark a booking as checked out")
    public ResponseEntity<ApiResponse<HouseBookingResponse>> checkOut(@PathVariable UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Checked out", bookingService.checkOut(partner(), bookingId)));
    }

    // ── Reviews ────────────────────────────────────────────────────────────────

    @GetMapping("/houses/{id}/reviews")
    @Operation(summary = "List a house's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        houseService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }

    @PostMapping("/house-reviews/{reviewId}/reply")
    @Operation(summary = "Reply to a guest review (also edits an existing reply)")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> reply(@PathVariable UUID reviewId,
                                                                     @Valid @RequestBody ReviewReplyRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Reply posted",
                reviewService.reply(partner(), reviewId, req.getReply())));
    }

    @DeleteMapping("/house-reviews/{reviewId}/reply")
    @Operation(summary = "Delete your reply to a guest review")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> deleteReply(@PathVariable UUID reviewId) {
        return ResponseEntity.ok(ApiResponse.success("Reply deleted", reviewService.deleteReply(partner(), reviewId)));
    }
}
