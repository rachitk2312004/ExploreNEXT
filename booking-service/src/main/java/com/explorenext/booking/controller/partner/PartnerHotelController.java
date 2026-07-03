package com.explorenext.booking.controller.partner;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.Hotel;
import com.explorenext.booking.entity.HotelRoom;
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
@Tag(name = "Partner Hotels", description = "Hotel + room management, images, availability, bookings, and dashboard for the owning partner")
public class PartnerHotelController {

    private final PartnerAccessService partnerAccess;
    private final HotelService hotelService;
    private final HotelRoomService roomService;
    private final PropertyImageService imageService;
    private final HotelAvailabilityService availabilityService;
    private final HotelBookingService bookingService;
    private final HotelDashboardService dashboardService;
    private final PropertyReviewService reviewService;

    private Partner partner() {
        return partnerAccess.requirePartner();
    }

    // ── Hotel CRUD ────────────────────────────────────────────────────────────

    @GetMapping("/hotels")
    @Operation(summary = "List the partner's hotels")
    public ResponseEntity<ApiResponse<List<HotelResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Hotels", hotelService.listForPartner(partner())));
    }

    @GetMapping("/hotels/{id}")
    @Operation(summary = "Get one of the partner's hotels with rooms and images")
    public ResponseEntity<ApiResponse<HotelResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Hotel", hotelService.getForPartner(partner(), id)));
    }

    @PostMapping("/hotels")
    @Operation(summary = "Create a hotel (starts as DRAFT)")
    public ResponseEntity<ApiResponse<HotelResponse>> create(@Valid @RequestBody HotelUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Hotel created", hotelService.create(partner(), req)));
    }

    @PutMapping("/hotels/{id}")
    @Operation(summary = "Update a hotel")
    public ResponseEntity<ApiResponse<HotelResponse>> update(@PathVariable UUID id,
                                                             @Valid @RequestBody HotelUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Hotel updated", hotelService.update(partner(), id, req)));
    }

    @DeleteMapping("/hotels/{id}")
    @Operation(summary = "Soft-delete a hotel and its rooms")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        hotelService.delete(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Hotel deleted", null));
    }

    @PatchMapping("/hotels/{id}/status")
    @Operation(summary = "Submit for review (PENDING) or withdraw to DRAFT")
    public ResponseEntity<ApiResponse<HotelResponse>> status(@PathVariable UUID id,
                                                             @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                hotelService.partnerUpdateStatus(partner(), id, req.getStatus())));
    }

    // ── Hotel images ──────────────────────────────────────────────────────────

    @GetMapping("/hotels/{id}/images")
    @Operation(summary = "List hotel images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> hotelImages(@PathVariable UUID id) {
        hotelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Images",
                imageService.list(PropertyImageService.OWNER_HOTEL, id)));
    }

    @PostMapping(value = "/hotels/{id}/images", consumes = "multipart/form-data")
    @Operation(summary = "Upload a hotel image")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadHotelImage(@PathVariable UUID id,
                                                                               @RequestParam("file") MultipartFile file) {
        hotelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded",
                imageService.upload(PropertyImageService.OWNER_HOTEL, id, file)));
    }

    @DeleteMapping("/hotels/{id}/images/{imageId}")
    @Operation(summary = "Delete a hotel image")
    public ResponseEntity<ApiResponse<Void>> deleteHotelImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        hotelService.requireOwned(partner(), id);
        imageService.delete(PropertyImageService.OWNER_HOTEL, id, imageId);
        return ResponseEntity.ok(ApiResponse.success("Image deleted", null));
    }

    @PutMapping("/hotels/{id}/images/reorder")
    @Operation(summary = "Reorder hotel images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> reorderHotelImages(@PathVariable UUID id,
                                                                                       @Valid @RequestBody ImageReorderRequest req) {
        hotelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Reordered",
                imageService.reorder(PropertyImageService.OWNER_HOTEL, id, req.getOrderedImageIds())));
    }

    @PutMapping("/hotels/{id}/images/{imageId}/thumbnail")
    @Operation(summary = "Set hotel thumbnail image")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> hotelThumbnail(@PathVariable UUID id,
                                                                                   @PathVariable UUID imageId) {
        hotelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Thumbnail set",
                imageService.setThumbnail(PropertyImageService.OWNER_HOTEL, id, imageId)));
    }

    // ── Rooms ─────────────────────────────────────────────────────────────────

    @GetMapping("/hotels/{id}/rooms")
    @Operation(summary = "List rooms for a hotel")
    public ResponseEntity<ApiResponse<List<HotelRoomResponse>>> rooms(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Rooms", roomService.list(partner(), id)));
    }

    @PostMapping("/hotels/{id}/rooms")
    @Operation(summary = "Create a room type")
    public ResponseEntity<ApiResponse<HotelRoomResponse>> createRoom(@PathVariable UUID id,
                                                                     @Valid @RequestBody HotelRoomUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Room created", roomService.create(partner(), id, req)));
    }

    @PutMapping("/rooms/{roomId}")
    @Operation(summary = "Update a room type")
    public ResponseEntity<ApiResponse<HotelRoomResponse>> updateRoom(@PathVariable UUID roomId,
                                                                     @Valid @RequestBody HotelRoomUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Room updated", roomService.update(partner(), roomId, req)));
    }

    @DeleteMapping("/rooms/{roomId}")
    @Operation(summary = "Soft-delete a room")
    public ResponseEntity<ApiResponse<Void>> deleteRoom(@PathVariable UUID roomId) {
        roomService.delete(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Room deleted", null));
    }

    @PostMapping("/rooms/{roomId}/duplicate")
    @Operation(summary = "Duplicate a room type")
    public ResponseEntity<ApiResponse<HotelRoomResponse>> duplicateRoom(@PathVariable UUID roomId) {
        return ResponseEntity.ok(ApiResponse.success("Room duplicated", roomService.duplicate(partner(), roomId)));
    }

    @PostMapping("/rooms/{roomId}/archive")
    @Operation(summary = "Archive a room")
    public ResponseEntity<ApiResponse<HotelRoomResponse>> archiveRoom(@PathVariable UUID roomId) {
        return ResponseEntity.ok(ApiResponse.success("Room archived", roomService.archive(partner(), roomId)));
    }

    @PostMapping("/rooms/{roomId}/restore")
    @Operation(summary = "Restore an archived room")
    public ResponseEntity<ApiResponse<HotelRoomResponse>> restoreRoom(@PathVariable UUID roomId) {
        return ResponseEntity.ok(ApiResponse.success("Room restored", roomService.restore(partner(), roomId)));
    }

    @PatchMapping("/rooms/{roomId}/visibility")
    @Operation(summary = "Toggle room visibility")
    public ResponseEntity<ApiResponse<HotelRoomResponse>> roomVisibility(@PathVariable UUID roomId,
                                                                         @RequestParam boolean visible) {
        return ResponseEntity.ok(ApiResponse.success("Visibility updated",
                roomService.setVisibility(partner(), roomId, visible)));
    }

    // ── Room images ─────────────────────────────────────────────────────────

    @GetMapping("/rooms/{roomId}/images")
    @Operation(summary = "List room images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> roomImages(@PathVariable UUID roomId) {
        roomService.requireOwnedRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Images",
                imageService.list(PropertyImageService.OWNER_HOTEL_ROOM, roomId)));
    }

    @PostMapping(value = "/rooms/{roomId}/images", consumes = "multipart/form-data")
    @Operation(summary = "Upload a room image")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadRoomImage(@PathVariable UUID roomId,
                                                                              @RequestParam("file") MultipartFile file) {
        roomService.requireOwnedRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded",
                imageService.upload(PropertyImageService.OWNER_HOTEL_ROOM, roomId, file)));
    }

    @DeleteMapping("/rooms/{roomId}/images/{imageId}")
    @Operation(summary = "Delete a room image")
    public ResponseEntity<ApiResponse<Void>> deleteRoomImage(@PathVariable UUID roomId, @PathVariable UUID imageId) {
        roomService.requireOwnedRoom(partner(), roomId);
        imageService.delete(PropertyImageService.OWNER_HOTEL_ROOM, roomId, imageId);
        return ResponseEntity.ok(ApiResponse.success("Image deleted", null));
    }

    @PutMapping("/rooms/{roomId}/images/reorder")
    @Operation(summary = "Reorder room images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> reorderRoomImages(@PathVariable UUID roomId,
                                                                                      @Valid @RequestBody ImageReorderRequest req) {
        roomService.requireOwnedRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Reordered",
                imageService.reorder(PropertyImageService.OWNER_HOTEL_ROOM, roomId, req.getOrderedImageIds())));
    }

    @PutMapping("/rooms/{roomId}/images/{imageId}/thumbnail")
    @Operation(summary = "Set room thumbnail image")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> roomThumbnail(@PathVariable UUID roomId,
                                                                                  @PathVariable UUID imageId) {
        roomService.requireOwnedRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Thumbnail set",
                imageService.setThumbnail(PropertyImageService.OWNER_HOTEL_ROOM, roomId, imageId)));
    }

    // ── Availability calendar ─────────────────────────────────────────────────

    @GetMapping("/rooms/{roomId}/availability")
    @Operation(summary = "Room availability calendar")
    public ResponseEntity<ApiResponse<RoomAvailabilityResponse>> availability(
            @PathVariable UUID roomId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        HotelRoom room = roomService.requireOwnedRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Availability",
                availabilityService.buildCalendar(room, from, to)));
    }

    @PostMapping("/rooms/{roomId}/availability/block")
    @Operation(summary = "Block / mark maintenance for a date range")
    public ResponseEntity<ApiResponse<RoomAvailabilityResponse>> block(@PathVariable UUID roomId,
                                                                       @Valid @RequestBody BlockDatesRequest req) {
        HotelRoom room = roomService.requireOwnedRoom(partner(), roomId);
        availabilityService.block(room, req.getFrom(), req.getTo(), req.getReason(), req.isMaintenance());
        return ResponseEntity.ok(ApiResponse.success("Dates blocked",
                availabilityService.buildCalendar(room, req.getFrom(), req.getTo())));
    }

    @PostMapping("/rooms/{roomId}/availability/reopen")
    @Operation(summary = "Reopen previously blocked dates")
    public ResponseEntity<ApiResponse<RoomAvailabilityResponse>> reopen(@PathVariable UUID roomId,
                                                                        @Valid @RequestBody BlockDatesRequest req) {
        HotelRoom room = roomService.requireOwnedRoom(partner(), roomId);
        availabilityService.reopen(room, req.getFrom(), req.getTo());
        return ResponseEntity.ok(ApiResponse.success("Dates reopened",
                availabilityService.buildCalendar(room, req.getFrom(), req.getTo())));
    }

    // ── Bookings (partner side) ───────────────────────────────────────────────

    @GetMapping("/hotel-bookings")
    @Operation(summary = "List all hotel bookings for the partner")
    public ResponseEntity<ApiResponse<PageResponse<HotelBookingResponse>>> bookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings",
                bookingService.partnerBookings(partner(), page, size)));
    }

    @GetMapping("/hotels/{id}/bookings")
    @Operation(summary = "List bookings for a specific hotel")
    public ResponseEntity<ApiResponse<PageResponse<HotelBookingResponse>>> hotelBookings(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        hotelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Bookings",
                bookingService.hotelBookings(id, page, size)));
    }

    @PostMapping("/hotel-bookings/{bookingId}/confirm")
    @Operation(summary = "Confirm a pending booking")
    public ResponseEntity<ApiResponse<HotelBookingResponse>> confirm(@PathVariable UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Confirmed", bookingService.partnerConfirm(partner(), bookingId)));
    }

    @PostMapping("/hotel-bookings/{bookingId}/cancel")
    @Operation(summary = "Cancel a booking as the host")
    public ResponseEntity<ApiResponse<HotelBookingResponse>> cancel(@PathVariable UUID bookingId,
                                                                    @RequestBody(required = false) HotelBookingActionRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Cancelled", bookingService.cancelByPartner(partner(), bookingId, reason)));
    }

    @PostMapping("/hotel-bookings/{bookingId}/check-in")
    @Operation(summary = "Mark a booking as checked in")
    public ResponseEntity<ApiResponse<HotelBookingResponse>> checkIn(@PathVariable UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Checked in", bookingService.checkIn(partner(), bookingId)));
    }

    @PostMapping("/hotel-bookings/{bookingId}/check-out")
    @Operation(summary = "Mark a booking as checked out")
    public ResponseEntity<ApiResponse<HotelBookingResponse>> checkOut(@PathVariable UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Checked out", bookingService.checkOut(partner(), bookingId)));
    }

    // ── Dashboard + reviews ───────────────────────────────────────────────────

    @GetMapping("/hotels/dashboard")
    @Operation(summary = "Hotel dashboard KPIs (occupancy, ADR, RevPAR, revenue, ...)")
    public ResponseEntity<ApiResponse<HotelDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success("Dashboard", dashboardService.dashboard(partner())));
    }

    @PostMapping("/hotel-reviews/{reviewId}/reply")
    @Operation(summary = "Reply to a guest review (also edits an existing reply)")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> reply(@PathVariable UUID reviewId,
                                                                     @Valid @RequestBody ReviewReplyRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Reply posted",
                reviewService.reply(partner(), reviewId, req.getReply())));
    }

    @DeleteMapping("/hotel-reviews/{reviewId}/reply")
    @Operation(summary = "Delete your reply to a guest review")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> deleteReply(@PathVariable UUID reviewId) {
        return ResponseEntity.ok(ApiResponse.success("Reply deleted",
                reviewService.deleteReply(partner(), reviewId)));
    }
}
