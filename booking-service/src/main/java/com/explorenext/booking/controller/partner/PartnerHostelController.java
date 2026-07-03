package com.explorenext.booking.controller.partner;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.HostelDorm;
import com.explorenext.booking.entity.HostelPrivateRoom;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.BedStatus;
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
@Tag(name = "Partner Hostels", description = "Hostel, dorm, bed, and private-room management, images, availability, bookings, and dashboard")
public class PartnerHostelController {

    private final PartnerAccessService partnerAccess;
    private final HostelService hostelService;
    private final HostelInventoryService inventoryService;
    private final PropertyImageService imageService;
    private final HostelAvailabilityService availabilityService;
    private final HostelBookingService bookingService;
    private final HostelDashboardService dashboardService;
    private final HostelReviewService reviewService;

    private Partner partner() {
        return partnerAccess.requirePartner();
    }

    // ── Hostel CRUD ────────────────────────────────────────────────────────────

    @GetMapping("/hostels")
    @Operation(summary = "List the partner's hostels")
    public ResponseEntity<ApiResponse<List<HostelResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Hostels", hostelService.listForPartner(partner())));
    }

    @GetMapping("/hostels/dashboard")
    @Operation(summary = "Hostel dashboard KPIs (occupancy, beds available, revenue, ...)")
    public ResponseEntity<ApiResponse<HostelDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success("Dashboard", dashboardService.dashboard(partner())));
    }

    @GetMapping("/hostels/{id}")
    @Operation(summary = "Get one of the partner's hostels with dorms, beds, and rooms")
    public ResponseEntity<ApiResponse<HostelResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Hostel", hostelService.getForPartner(partner(), id)));
    }

    @PostMapping("/hostels")
    @Operation(summary = "Create a hostel (starts as DRAFT)")
    public ResponseEntity<ApiResponse<HostelResponse>> create(@Valid @RequestBody HostelUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Hostel created", hostelService.create(partner(), req)));
    }

    @PutMapping("/hostels/{id}")
    @Operation(summary = "Update a hostel")
    public ResponseEntity<ApiResponse<HostelResponse>> update(@PathVariable UUID id,
                                                              @Valid @RequestBody HostelUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Hostel updated", hostelService.update(partner(), id, req)));
    }

    @DeleteMapping("/hostels/{id}")
    @Operation(summary = "Soft-delete a hostel and its dorms/beds/rooms")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        hostelService.delete(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Hostel deleted", null));
    }

    @PatchMapping("/hostels/{id}/status")
    @Operation(summary = "Submit for review (PENDING) or withdraw to DRAFT")
    public ResponseEntity<ApiResponse<HostelResponse>> status(@PathVariable UUID id,
                                                              @Valid @RequestBody HotelStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                hostelService.partnerUpdateStatus(partner(), id, req.getStatus())));
    }

    // ── Hostel images ──────────────────────────────────────────────────────────

    @GetMapping("/hostels/{id}/images")
    @Operation(summary = "List hostel images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> hostelImages(@PathVariable UUID id) {
        hostelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Images",
                imageService.list(PropertyImageService.OWNER_HOSTEL, id)));
    }

    @PostMapping(value = "/hostels/{id}/images", consumes = "multipart/form-data")
    @Operation(summary = "Upload a hostel image")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadHostelImage(@PathVariable UUID id,
                                                                                @RequestParam("file") MultipartFile file) {
        hostelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded",
                imageService.upload(PropertyImageService.OWNER_HOSTEL, id, file)));
    }

    @DeleteMapping("/hostels/{id}/images/{imageId}")
    @Operation(summary = "Delete a hostel image")
    public ResponseEntity<ApiResponse<Void>> deleteHostelImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        hostelService.requireOwned(partner(), id);
        imageService.delete(PropertyImageService.OWNER_HOSTEL, id, imageId);
        return ResponseEntity.ok(ApiResponse.success("Image deleted", null));
    }

    @PutMapping("/hostels/{id}/images/reorder")
    @Operation(summary = "Reorder hostel images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> reorderHostelImages(@PathVariable UUID id,
                                                                                        @Valid @RequestBody ImageReorderRequest req) {
        hostelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Reordered",
                imageService.reorder(PropertyImageService.OWNER_HOSTEL, id, req.getOrderedImageIds())));
    }

    @PutMapping("/hostels/{id}/images/{imageId}/thumbnail")
    @Operation(summary = "Set hostel thumbnail image")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> hostelThumbnail(@PathVariable UUID id,
                                                                                    @PathVariable UUID imageId) {
        hostelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Thumbnail set",
                imageService.setThumbnail(PropertyImageService.OWNER_HOSTEL, id, imageId)));
    }

    // ── Dorms ──────────────────────────────────────────────────────────────────

    @GetMapping("/hostels/{id}/dorms")
    @Operation(summary = "List dorms for a hostel")
    public ResponseEntity<ApiResponse<List<HostelDormResponse>>> dorms(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Dorms", inventoryService.listDorms(partner(), id)));
    }

    @PostMapping("/hostels/{id}/dorms")
    @Operation(summary = "Create a dorm (optionally auto-generate its beds)")
    public ResponseEntity<ApiResponse<HostelDormResponse>> createDorm(@PathVariable UUID id,
                                                                      @Valid @RequestBody HostelDormUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Dorm created", inventoryService.createDorm(partner(), id, req)));
    }

    @PutMapping("/dorms/{dormId}")
    @Operation(summary = "Update a dorm")
    public ResponseEntity<ApiResponse<HostelDormResponse>> updateDorm(@PathVariable UUID dormId,
                                                                      @Valid @RequestBody HostelDormUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Dorm updated", inventoryService.updateDorm(partner(), dormId, req)));
    }

    @DeleteMapping("/dorms/{dormId}")
    @Operation(summary = "Soft-delete a dorm and its beds")
    public ResponseEntity<ApiResponse<Void>> deleteDorm(@PathVariable UUID dormId) {
        inventoryService.deleteDorm(partner(), dormId);
        return ResponseEntity.ok(ApiResponse.success("Dorm deleted", null));
    }

    @PatchMapping("/dorms/{dormId}/visibility")
    @Operation(summary = "Toggle dorm visibility")
    public ResponseEntity<ApiResponse<HostelDormResponse>> dormVisibility(@PathVariable UUID dormId,
                                                                          @RequestParam boolean visible) {
        return ResponseEntity.ok(ApiResponse.success("Visibility updated",
                inventoryService.setDormVisibility(partner(), dormId, visible)));
    }

    @GetMapping("/dorms/{dormId}/availability")
    @Operation(summary = "Dorm bed availability calendar")
    public ResponseEntity<ApiResponse<HostelBedCalendarResponse>> dormAvailability(
            @PathVariable UUID dormId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        HostelDorm dorm = inventoryService.requireOwnedDorm(partner(), dormId);
        return ResponseEntity.ok(ApiResponse.success("Availability",
                availabilityService.buildDormCalendar(dorm, from, to)));
    }

    @PostMapping("/dorms/{dormId}/availability/block")
    @Operation(summary = "Block / mark maintenance or cleaning for a dorm date range")
    public ResponseEntity<ApiResponse<HostelBedCalendarResponse>> blockDorm(@PathVariable UUID dormId,
                                                                            @Valid @RequestBody BlockDatesRequest req) {
        HostelDorm dorm = inventoryService.requireOwnedDorm(partner(), dormId);
        availabilityService.blockDorm(dorm, req.getFrom(), req.getTo(), req.getReason(), req.isMaintenance());
        return ResponseEntity.ok(ApiResponse.success("Dates blocked",
                availabilityService.buildDormCalendar(dorm, req.getFrom(), req.getTo())));
    }

    @PostMapping("/dorms/{dormId}/availability/reopen")
    @Operation(summary = "Reopen previously blocked dorm dates")
    public ResponseEntity<ApiResponse<HostelBedCalendarResponse>> reopenDorm(@PathVariable UUID dormId,
                                                                             @Valid @RequestBody BlockDatesRequest req) {
        HostelDorm dorm = inventoryService.requireOwnedDorm(partner(), dormId);
        availabilityService.reopenDorm(dorm, req.getFrom(), req.getTo());
        return ResponseEntity.ok(ApiResponse.success("Dates reopened",
                availabilityService.buildDormCalendar(dorm, req.getFrom(), req.getTo())));
    }

    // ── Beds ───────────────────────────────────────────────────────────────────

    @GetMapping("/dorms/{dormId}/beds")
    @Operation(summary = "List beds in a dorm")
    public ResponseEntity<ApiResponse<List<HostelBedResponse>>> beds(@PathVariable UUID dormId) {
        return ResponseEntity.ok(ApiResponse.success("Beds", inventoryService.listBeds(partner(), dormId)));
    }

    @PostMapping("/dorms/{dormId}/beds")
    @Operation(summary = "Add a bed to a dorm")
    public ResponseEntity<ApiResponse<HostelBedResponse>> createBed(@PathVariable UUID dormId,
                                                                    @Valid @RequestBody HostelBedUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Bed created", inventoryService.createBed(partner(), dormId, req)));
    }

    @PutMapping("/beds/{bedId}")
    @Operation(summary = "Update a bed")
    public ResponseEntity<ApiResponse<HostelBedResponse>> updateBed(@PathVariable UUID bedId,
                                                                    @Valid @RequestBody HostelBedUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Bed updated", inventoryService.updateBed(partner(), bedId, req)));
    }

    @DeleteMapping("/beds/{bedId}")
    @Operation(summary = "Soft-delete a bed")
    public ResponseEntity<ApiResponse<Void>> deleteBed(@PathVariable UUID bedId) {
        inventoryService.deleteBed(partner(), bedId);
        return ResponseEntity.ok(ApiResponse.success("Bed deleted", null));
    }

    @PatchMapping("/beds/{bedId}/status")
    @Operation(summary = "Set a bed's operational status (AVAILABLE / MAINTENANCE / ...)")
    public ResponseEntity<ApiResponse<HostelBedResponse>> bedStatus(@PathVariable UUID bedId,
                                                                    @RequestParam BedStatus status) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                inventoryService.setBedStatus(partner(), bedId, status)));
    }

    // ── Private rooms ──────────────────────────────────────────────────────────

    @GetMapping("/hostels/{id}/private-rooms")
    @Operation(summary = "List private rooms for a hostel")
    public ResponseEntity<ApiResponse<List<HostelPrivateRoomResponse>>> privateRooms(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Private rooms", inventoryService.listPrivateRooms(partner(), id)));
    }

    @PostMapping("/hostels/{id}/private-rooms")
    @Operation(summary = "Create a private room")
    public ResponseEntity<ApiResponse<HostelPrivateRoomResponse>> createPrivateRoom(@PathVariable UUID id,
                                                                                    @Valid @RequestBody HostelPrivateRoomUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Private room created",
                inventoryService.createPrivateRoom(partner(), id, req)));
    }

    @PutMapping("/private-rooms/{roomId}")
    @Operation(summary = "Update a private room")
    public ResponseEntity<ApiResponse<HostelPrivateRoomResponse>> updatePrivateRoom(@PathVariable UUID roomId,
                                                                                    @Valid @RequestBody HostelPrivateRoomUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Private room updated",
                inventoryService.updatePrivateRoom(partner(), roomId, req)));
    }

    @DeleteMapping("/private-rooms/{roomId}")
    @Operation(summary = "Soft-delete a private room")
    public ResponseEntity<ApiResponse<Void>> deletePrivateRoom(@PathVariable UUID roomId) {
        inventoryService.deletePrivateRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Private room deleted", null));
    }

    @PatchMapping("/private-rooms/{roomId}/visibility")
    @Operation(summary = "Toggle private-room visibility")
    public ResponseEntity<ApiResponse<HostelPrivateRoomResponse>> privateRoomVisibility(@PathVariable UUID roomId,
                                                                                        @RequestParam boolean visible) {
        return ResponseEntity.ok(ApiResponse.success("Visibility updated",
                inventoryService.setPrivateRoomVisibility(partner(), roomId, visible)));
    }

    @GetMapping("/private-rooms/{roomId}/availability")
    @Operation(summary = "Private-room availability calendar")
    public ResponseEntity<ApiResponse<RoomAvailabilityResponse>> privateRoomAvailability(
            @PathVariable UUID roomId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        HostelPrivateRoom room = inventoryService.requireOwnedPrivateRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Availability",
                availabilityService.buildPrivateRoomCalendar(room, from, to)));
    }

    @GetMapping("/private-rooms/{roomId}/images")
    @Operation(summary = "List private-room images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> privateRoomImages(@PathVariable UUID roomId) {
        inventoryService.requireOwnedPrivateRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Images",
                imageService.list(PropertyImageService.OWNER_HOSTEL_PRIVATE_ROOM, roomId)));
    }

    @PostMapping(value = "/private-rooms/{roomId}/images", consumes = "multipart/form-data")
    @Operation(summary = "Upload a private-room image")
    public ResponseEntity<ApiResponse<PropertyImageResponse>> uploadPrivateRoomImage(@PathVariable UUID roomId,
                                                                                     @RequestParam("file") MultipartFile file) {
        inventoryService.requireOwnedPrivateRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded",
                imageService.upload(PropertyImageService.OWNER_HOSTEL_PRIVATE_ROOM, roomId, file)));
    }

    @DeleteMapping("/private-rooms/{roomId}/images/{imageId}")
    @Operation(summary = "Delete a private-room image")
    public ResponseEntity<ApiResponse<Void>> deletePrivateRoomImage(@PathVariable UUID roomId, @PathVariable UUID imageId) {
        inventoryService.requireOwnedPrivateRoom(partner(), roomId);
        imageService.delete(PropertyImageService.OWNER_HOSTEL_PRIVATE_ROOM, roomId, imageId);
        return ResponseEntity.ok(ApiResponse.success("Image deleted", null));
    }

    @PutMapping("/private-rooms/{roomId}/images/reorder")
    @Operation(summary = "Reorder private-room images")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> reorderPrivateRoomImages(@PathVariable UUID roomId,
                                                                                             @Valid @RequestBody ImageReorderRequest req) {
        inventoryService.requireOwnedPrivateRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Reordered",
                imageService.reorder(PropertyImageService.OWNER_HOSTEL_PRIVATE_ROOM, roomId, req.getOrderedImageIds())));
    }

    @PutMapping("/private-rooms/{roomId}/images/{imageId}/thumbnail")
    @Operation(summary = "Set private-room thumbnail image")
    public ResponseEntity<ApiResponse<List<PropertyImageResponse>>> privateRoomThumbnail(@PathVariable UUID roomId,
                                                                                         @PathVariable UUID imageId) {
        inventoryService.requireOwnedPrivateRoom(partner(), roomId);
        return ResponseEntity.ok(ApiResponse.success("Thumbnail set",
                imageService.setThumbnail(PropertyImageService.OWNER_HOSTEL_PRIVATE_ROOM, roomId, imageId)));
    }

    // ── Bookings (partner side) ──────────────────────────────────────────────

    @GetMapping("/hostel-bookings")
    @Operation(summary = "List all hostel bookings for the partner")
    public ResponseEntity<ApiResponse<PageResponse<HostelBookingResponse>>> bookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.partnerBookings(partner(), page, size)));
    }

    @GetMapping("/hostels/{id}/bookings")
    @Operation(summary = "List bookings for a specific hostel")
    public ResponseEntity<ApiResponse<PageResponse<HostelBookingResponse>>> hostelBookings(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        hostelService.requireOwned(partner(), id);
        return ResponseEntity.ok(ApiResponse.success("Bookings", bookingService.hostelBookings(id, page, size)));
    }

    @PostMapping("/hostel-bookings/{bookingId}/confirm")
    @Operation(summary = "Confirm a pending booking")
    public ResponseEntity<ApiResponse<HostelBookingResponse>> confirm(@PathVariable UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Confirmed", bookingService.partnerConfirm(partner(), bookingId)));
    }

    @PostMapping("/hostel-bookings/{bookingId}/cancel")
    @Operation(summary = "Cancel a booking as the host")
    public ResponseEntity<ApiResponse<HostelBookingResponse>> cancel(@PathVariable UUID bookingId,
                                                                     @RequestBody(required = false) HotelBookingActionRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Cancelled", bookingService.cancelByPartner(partner(), bookingId, reason)));
    }

    @PostMapping("/hostel-bookings/{bookingId}/check-in")
    @Operation(summary = "Mark a booking as checked in")
    public ResponseEntity<ApiResponse<HostelBookingResponse>> checkIn(@PathVariable UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Checked in", bookingService.checkIn(partner(), bookingId)));
    }

    @PostMapping("/hostel-bookings/{bookingId}/check-out")
    @Operation(summary = "Mark a booking as checked out")
    public ResponseEntity<ApiResponse<HostelBookingResponse>> checkOut(@PathVariable UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Checked out", bookingService.checkOut(partner(), bookingId)));
    }

    // ── Reviews ────────────────────────────────────────────────────────────────

    @PostMapping("/hostel-reviews/{reviewId}/reply")
    @Operation(summary = "Reply to a guest review (also edits an existing reply)")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> reply(@PathVariable UUID reviewId,
                                                                     @Valid @RequestBody ReviewReplyRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Reply posted",
                reviewService.reply(partner(), reviewId, req.getReply())));
    }

    @DeleteMapping("/hostel-reviews/{reviewId}/reply")
    @Operation(summary = "Delete your reply to a guest review")
    public ResponseEntity<ApiResponse<PropertyReviewResponse>> deleteReply(@PathVariable UUID reviewId) {
        return ResponseEntity.ok(ApiResponse.success("Reply deleted", reviewService.deleteReply(partner(), reviewId)));
    }
}
