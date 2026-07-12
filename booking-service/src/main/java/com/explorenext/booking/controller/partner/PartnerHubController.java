package com.explorenext.booking.controller.partner;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.security.PartnerAccessService;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/partner")
@RequiredArgsConstructor
@Tag(name = "Partner Hub", description = "Partner dashboard, listings, bookings, analytics, earnings, reviews, support, chats, settings")
public class PartnerHubController {

    private final PartnerAccessService partnerAccess;
    private final PartnerDashboardService dashboardService;
    private final PartnerListingService listingService;
    private final PartnerBookingService partnerBookingService;
    private final PartnerAnalyticsService partnerAnalyticsService;
    private final PartnerEarningsService earningsService;
    private final PartnerReviewService reviewService;
    private final PartnerSupportService supportService;
    private final PartnerChatService chatService;
    private final PartnerPlaceSuggestionService placeSuggestionService;
    private final PartnerSettingsService settingsService;
    private final PartnerCalendarService calendarService;

    private Partner partner() {
        return partnerAccess.requirePartner();
    }

    // ── Dashboard ───────────────────────────────────────────────────────────

    @GetMapping("/dashboard")
    @Operation(summary = "Partner dashboard KPIs and recent activity")
    public ResponseEntity<ApiResponse<PartnerDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success("Dashboard", dashboardService.getDashboard(partner())));
    }

    @GetMapping("/calendar")
    @Operation(summary = "Aggregated partner-owned schedule events for a date range (to exclusive)")
    public ResponseEntity<ApiResponse<List<PartnerCalendarEventResponse>>> calendar(
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
            java.time.LocalDate from,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
            java.time.LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success("Calendar", calendarService.events(partner(), from, to)));
    }

    // ── Listings ──────────────────────────────────────────────────────────────

    @GetMapping("/listings")
    @Operation(summary = "List partner listings with pagination, search, and filters")
    public ResponseEntity<ApiResponse<PageResponse<InventoryDetailResponse>>> listListings(
            @ModelAttribute PartnerPageRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Listings", listingService.list(partner(), req)));
    }

    @GetMapping("/listings/{id}")
    @Operation(summary = "Get listing detail by ID")
    public ResponseEntity<ApiResponse<InventoryDetailResponse>> getListing(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Listing", listingService.getById(partner(), id)));
    }

    @PostMapping("/listings")
    @Operation(summary = "Create a new listing")
    public ResponseEntity<ApiResponse<InventoryDetailResponse>> createListing(
            @Valid @RequestBody CreateInventoryRequest req) {
        var result = listingService.create(partner(), req, SecurityUtils.currentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Listing created", result));
    }

    @PutMapping("/listings/{id}")
    @Operation(summary = "Update a listing")
    public ResponseEntity<ApiResponse<InventoryDetailResponse>> updateListing(
            @PathVariable UUID id, @Valid @RequestBody UpdateInventoryRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Listing updated",
                listingService.update(partner(), id, req, SecurityUtils.currentUserId())));
    }

    @DeleteMapping("/listings/{id}")
    @Operation(summary = "Delete a listing (soft delete)")
    public ResponseEntity<ApiResponse<Void>> deleteListing(@PathVariable UUID id) {
        listingService.delete(partner(), id, SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Listing deleted", null));
    }

    @PatchMapping("/listings/{id}/status")
    @Operation(summary = "Update listing status (ACTIVE, DRAFT, INACTIVE, SUSPENDED)")
    public ResponseEntity<ApiResponse<InventoryDetailResponse>> patchListingStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateListingStatusRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                listingService.updateStatus(partner(), id, req, SecurityUtils.currentUserId())));
    }

    @PostMapping(value = "/listings/{id}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload listing image")
    public ResponseEntity<ApiResponse<InventoryDetailResponse>> uploadListingMedia(
            @PathVariable UUID id,
            @RequestParam MultipartFile file,
            @RequestParam(defaultValue = "0") int order) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Media uploaded",
                listingService.uploadMedia(partner(), id, file, order, SecurityUtils.currentUserId())));
    }

    @PostMapping("/listings/{id}/availability")
    @Operation(summary = "Add availability slot to listing")
    public ResponseEntity<ApiResponse<InventoryDetailResponse>> addListingAvailability(
            @PathVariable UUID id, @Valid @RequestBody AvailabilitySlotRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Availability added",
                listingService.addAvailability(partner(), id, req, SecurityUtils.currentUserId())));
    }

    // ── Bookings ──────────────────────────────────────────────────────────────

    @GetMapping("/bookings")
    @Operation(summary = "List partner bookings with filters")
    public ResponseEntity<ApiResponse<PageResponse<BookingResponse>>> listBookings(
            @ModelAttribute PartnerBookingPageRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Bookings", partnerBookingService.list(partner(), req)));
    }

    @GetMapping("/bookings/{id}")
    @Operation(summary = "Get booking detail")
    public ResponseEntity<ApiResponse<BookingResponse>> getBooking(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Booking", partnerBookingService.getById(partner(), id)));
    }

    @PatchMapping("/bookings/{id}/status")
    @Operation(summary = "Update booking status (CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED)")
    public ResponseEntity<ApiResponse<BookingResponse>> patchBookingStatus(
            @PathVariable UUID id, @Valid @RequestBody PartnerBookingStatusRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                partnerBookingService.updateStatus(partner(), id, req, SecurityUtils.currentUserId())));
    }

    // ── Analytics ─────────────────────────────────────────────────────────────

    @GetMapping("/analytics")
    @Operation(summary = "Partner analytics with trends, occupancy, and revenue breakdown")
    public ResponseEntity<ApiResponse<PartnerAnalyticsResponse>> analytics(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        Instant end = to != null ? to : Instant.now();
        Instant start = from != null ? from : end.minus(30, ChronoUnit.DAYS);
        return ResponseEntity.ok(ApiResponse.success("Analytics",
                partnerAnalyticsService.getAnalytics(partner(), start, end)));
    }

    // ── Earnings ──────────────────────────────────────────────────────────────

    @GetMapping("/earnings")
    @Operation(summary = "Partner earnings, payouts, and transaction history")
    public ResponseEntity<ApiResponse<PartnerEarningsResponse>> earnings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(ApiResponse.success("Earnings", earningsService.getEarnings(partner(), page, limit)));
    }

    // ── Reviews ───────────────────────────────────────────────────────────────

    @GetMapping("/reviews")
    @Operation(summary = "List reviews for partner listings")
    public ResponseEntity<ApiResponse<PageResponse<PartnerReviewResponse>>> reviews(
            @ModelAttribute PartnerPageRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(partner(), req)));
    }

    @PostMapping("/reviews/{id}/reply")
    @Operation(summary = "Reply to a guest review")
    public ResponseEntity<ApiResponse<PartnerReviewResponse>> replyToReview(
            @PathVariable UUID id, @Valid @RequestBody ReviewReplyRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Reply posted",
                reviewService.reply(partner(), id, req)));
    }

    // ── Support ───────────────────────────────────────────────────────────────

    @PostMapping(value = "/support/ticket", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Create a support ticket with optional attachments")
    public ResponseEntity<ApiResponse<SupportTicketResponse>> createSupportTicket(
            @RequestParam String subject,
            @RequestParam String category,
            @RequestParam(defaultValue = "MEDIUM") String priority,
            @RequestParam String message,
            @RequestParam(required = false) MultipartFile[] attachments) {
        CreateSupportTicketRequest req = new CreateSupportTicketRequest();
        req.setSubject(subject);
        req.setCategory(com.explorenext.booking.enums.SupportTicketCategory.valueOf(category.toUpperCase()));
        req.setPriority(com.explorenext.booking.enums.SupportTicketPriority.valueOf(priority.toUpperCase()));
        req.setMessage(message);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Ticket created",
                supportService.createTicket(partner(), req, attachments)));
    }

    @PostMapping("/support/ticket")
    @Operation(summary = "Create a support ticket (JSON)")
    public ResponseEntity<ApiResponse<SupportTicketResponse>> createSupportTicketJson(
            @Valid @RequestBody CreateSupportTicketRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Ticket created",
                supportService.createTicket(partner(), req, null)));
    }

    @GetMapping("/support/tickets")
    @Operation(summary = "List support tickets")
    public ResponseEntity<ApiResponse<PageResponse<SupportTicketResponse>>> listSupportTickets(
            @ModelAttribute PartnerPageRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Tickets", supportService.listTickets(partner(), req)));
    }

    @GetMapping("/support/tickets/{id}")
    @Operation(summary = "Get support ticket detail")
    public ResponseEntity<ApiResponse<SupportTicketResponse>> getSupportTicket(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Ticket", supportService.getTicket(partner(), id)));
    }

    // ── Chats ─────────────────────────────────────────────────────────────────

    @GetMapping("/chats")
    @Operation(summary = "List partner chat rooms with unread counts")
    public ResponseEntity<ApiResponse<java.util.List<ChatRoomResponse>>> listChats() {
        return ResponseEntity.ok(ApiResponse.success("Chats",
                chatService.listChats(SecurityUtils.currentUserId())));
    }

    @PostMapping("/chats/admin")
    @Operation(summary = "Get or create admin support chat")
    public ResponseEntity<ApiResponse<ChatRoomResponse>> getOrCreateAdminChat() {
        return ResponseEntity.ok(ApiResponse.success("Chat room",
                chatService.getOrCreateAdminChat(SecurityUtils.currentUserId())));
    }

    @GetMapping("/chats/{id}/messages")
    @Operation(summary = "Get chat messages")
    public ResponseEntity<ApiResponse<PageResponse<MessageResponse>>> getChatMessages(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(ApiResponse.success("Messages",
                chatService.getMessages(id, SecurityUtils.currentUserId(), page, limit)));
    }

    @PostMapping("/chats/{id}/messages")
    @Operation(summary = "Send a chat message")
    public ResponseEntity<ApiResponse<MessageResponse>> sendChatMessage(
            @PathVariable UUID id, @Valid @RequestBody SendMessageRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Message sent",
                chatService.sendMessage(id, req, SecurityUtils.currentUserId())));
    }

    @PostMapping("/chats/{id}/read")
    @Operation(summary = "Mark chat messages as read")
    public ResponseEntity<ApiResponse<Void>> markChatRead(@PathVariable UUID id) {
        chatService.markRead(id, SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Marked read", null));
    }

    // ── Suggest Place ─────────────────────────────────────────────────────────

    @PostMapping(value = "/suggest-place", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Suggest a new place for admin approval")
    public ResponseEntity<ApiResponse<PlaceSuggestionResponse>> suggestPlaceMultipart(
            @RequestParam String name,
            @RequestParam String city,
            @RequestParam(required = false) String address,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) java.math.BigDecimal estimatedPrice,
            @RequestParam(required = false) String contactNumber,
            @RequestParam(required = false) MultipartFile[] images) {
        SuggestPlaceRequest req = new SuggestPlaceRequest();
        req.setName(name);
        req.setCity(city);
        req.setAddress(address);
        req.setState(state);
        req.setDescription(description);
        req.setEstimatedPrice(estimatedPrice);
        req.setContactNumber(contactNumber);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Suggestion submitted",
                placeSuggestionService.suggest(partner(), req, images)));
    }

    @PostMapping("/suggest-place")
    @Operation(summary = "Suggest a new place (JSON)")
    public ResponseEntity<ApiResponse<PlaceSuggestionResponse>> suggestPlace(
            @Valid @RequestBody SuggestPlaceRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Suggestion submitted",
                placeSuggestionService.suggest(partner(), req, null)));
    }

    // ── Settings ──────────────────────────────────────────────────────────────

    @GetMapping("/settings")
    @Operation(summary = "Get partner settings")
    public ResponseEntity<ApiResponse<PartnerSettingsResponse>> getSettings() {
        return ResponseEntity.ok(ApiResponse.success("Settings", settingsService.getSettings(partner())));
    }

    @PutMapping("/settings")
    @Operation(summary = "Update partner settings")
    public ResponseEntity<ApiResponse<PartnerSettingsResponse>> updateSettings(
            @Valid @RequestBody UpdatePartnerSettingsRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Settings updated", settingsService.updateSettings(partner(), req)));
    }

    @PostMapping(value = "/settings/profile-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload partner profile image")
    public ResponseEntity<ApiResponse<PartnerSettingsResponse>> uploadProfileImage(
            @RequestParam MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success("Profile image updated",
                settingsService.uploadProfileImage(partner(), file)));
    }
}
