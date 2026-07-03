package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.HotelSearchRequest;
import com.explorenext.booking.dto.request.PriceQuoteRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.HotelRoom;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.HotelRoomRepository;
import com.explorenext.booking.service.AmenityService;
import com.explorenext.booking.service.HotelPricingService;
import com.explorenext.booking.service.HotelSearchService;
import com.explorenext.booking.service.PropertyReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/hotels")
@RequiredArgsConstructor
@Tag(name = "Hotels (Public)", description = "Guest-facing hotel search, detail, pricing, reviews, and amenity catalog")
public class HotelController {

    private final HotelSearchService searchService;
    private final HotelPricingService pricingService;
    private final PropertyReviewService reviewService;
    private final AmenityService amenityService;
    private final HotelRoomRepository roomRepository;

    @GetMapping("/amenities")
    @Operation(summary = "Master amenity catalog used by property forms and filters")
    public ResponseEntity<ApiResponse<List<AmenityResponse>>> amenities() {
        return ResponseEntity.ok(ApiResponse.success("Amenities", amenityService.list()));
    }

    @GetMapping("/search")
    @Operation(summary = "Search hotels with filters, sorting, and pagination")
    public ResponseEntity<ApiResponse<PageResponse<HotelSummaryResponse>>> search(@ModelAttribute HotelSearchRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Results", searchService.search(req)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Guest hotel page: details, images, amenities, rooms, reviews, rating")
    public ResponseEntity<ApiResponse<HotelDetailResponse>> detail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Hotel", searchService.detail(id)));
    }

    @PostMapping("/quote")
    @Operation(summary = "Live pricing breakdown for a room and stay")
    public ResponseEntity<ApiResponse<PriceBreakdownResponse>> quote(@Valid @RequestBody PriceQuoteRequest req) {
        HotelRoom room = roomRepository.findByIdAndDeletedFalse(req.getRoomId())
                .orElseThrow(() -> new BookingException("Room not found", HttpStatus.NOT_FOUND));
        return ResponseEntity.ok(ApiResponse.success("Quote", pricingService.quote(
                room, req.getCheckIn(), req.getCheckOut(), req.getRooms(), req.getGuests(),
                req.getExtraBeds(), req.getCouponCode())));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "List a hotel's reviews")
    public ResponseEntity<ApiResponse<PageResponse<PropertyReviewResponse>>> reviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Reviews", reviewService.list(id, page, size)));
    }
}
