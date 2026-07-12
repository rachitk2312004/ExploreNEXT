package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Maps accommodation entities to API DTOs and normalizes CSV amenity/language fields. */
@Component
@RequiredArgsConstructor
public class HotelMapper {
    private final AppProperties props;

    public List<String> csvToList(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    public String listToCsv(List<String> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(","));
    }

    public PropertyImageResponse toImage(PropertyImage img) {
        return PropertyImageResponse.builder()
                .id(img.getId())
                .url(img.getUrl())
                .sortOrder(img.getSortOrder())
                .thumbnail(img.isThumbnail())
                .build();
    }

    public AmenityResponse toAmenity(Amenity a) {
        return AmenityResponse.builder()
                .key(a.getKey())
                .label(a.getLabel())
                .category(a.getCategory())
                .icon(a.getIcon())
                .build();
    }

    public HotelRoomResponse toRoom(HotelRoom r, List<PropertyImage> images) {
        return HotelRoomResponse.builder()
                .id(r.getId())
                .hotelId(r.getHotel().getId())
                .name(r.getName())
                .category(r.getCategory())
                .description(r.getDescription())
                .adults(r.getAdults())
                .children(r.getChildren())
                .maxGuests(r.getMaxGuests())
                .beds(r.getBeds())
                .bathrooms(r.getBathrooms())
                .areaSqft(r.getAreaSqft())
                .smokingAllowed(r.isSmokingAllowed())
                .currency(r.getCurrency())
                .basePrice(r.getBasePrice())
                .weekendPrice(r.getWeekendPrice())
                .seasonalPrice(r.getSeasonalPrice())
                .extraBedPrice(r.getExtraBedPrice())
                .extraGuestPrice(r.getExtraGuestPrice())
                .securityDeposit(r.getSecurityDeposit())
                .discountPercent(r.getDiscountPercent())
                .quantity(r.getQuantity())
                .availableQuantity(r.getAvailableQuantity())
                .minStayNights(r.getMinStayNights())
                .maxStayNights(r.getMaxStayNights())
                .amenities(csvToList(r.getAmenities()))
                .visible(r.isVisible())
                .active(r.isActive())
                .images(images == null ? List.of() : images.stream().map(this::toImage).collect(Collectors.toList()))
                .build();
    }

    public HotelResponse toHotel(Hotel h, List<PropertyImage> images, List<HotelRoomResponse> rooms,
                                 Double averageRating, long reviewCount) {
        return HotelResponse.builder()
                .id(h.getId())
                .partnerId(h.getPartner().getId())
                .name(h.getName())
                .description(h.getDescription())
                .starRating(h.getStarRating())
                .addressLine1(h.getAddressLine1())
                .city(h.getCity())
                .state(h.getState())
                .country(h.getCountry())
                .pincode(h.getPincode())
                .latitude(h.getLatitude())
                .longitude(h.getLongitude())
                .mapsLink(h.getMapsLink())
                .contactNumber(h.getContactNumber())
                .contactEmail(h.getContactEmail())
                .website(h.getWebsite())
                .gstNumber(h.getGstNumber())
                .panNumber(h.getPanNumber())
                .checkInTime(h.getCheckInTime())
                .checkOutTime(h.getCheckOutTime())
                .cancellationPolicy(h.getCancellationPolicy())
                .propertyRules(h.getPropertyRules())
                .amenities(csvToList(h.getAmenities()))
                .languages(csvToList(h.getLanguagesSpoken()))
                .logoUrl(h.getLogoUrl())
                .coverImageUrl(h.getCoverImageUrl())
                .status(h.getStatus())
                .featured(h.isFeatured())
                .moderationNote(h.getModerationNote())
                .roomCount(rooms == null ? 0 : rooms.size())
                .averageRating(averageRating)
                .reviewCount(reviewCount)
                .images(images == null ? List.of() : images.stream().map(this::toImage).collect(Collectors.toList()))
                .rooms(rooms == null ? List.of() : rooms)
                .createdAt(h.getCreatedAt())
                .updatedAt(h.getUpdatedAt())
                .build();
    }

    public PropertyReviewResponse toReview(PropertyReview r) {
        java.time.Instant editableUntil = r.getCreatedAt() == null ? null
                : r.getCreatedAt().plus(java.time.Duration.ofHours(props.getReview().getEditWindowHours()));
        return PropertyReviewResponse.builder()
                .id(r.getId())
                .userId(r.getUserId())
                .guestName(r.getGuestName())
                .rating(r.getRating())
                .cleanliness(r.getCleanliness())
                .location(r.getLocation())
                .staff(r.getStaff())
                .facilities(r.getFacilities())
                .value(r.getValue())
                .comment(r.getComment())
                .photos(csvToList(r.getPhotos()))
                .partnerReply(r.getPartnerReply())
                .partnerRepliedAt(r.getPartnerRepliedAt())
                .editableUntil(editableUntil)
                .createdAt(r.getCreatedAt())
                .build();
    }

    public HotelBookingResponse toBooking(HotelBooking b, String hotelName, String roomName) {
        PriceBreakdownResponse pricing = PriceBreakdownResponse.builder()
                .currency(b.getCurrency())
                .nights(b.getNights())
                .rooms(b.getRoomsCount())
                .guests(b.getGuestCount())
                .extraBeds(b.getExtraBeds())
                .roomSubtotal(b.getRoomSubtotal())
                .discountAmount(b.getDiscountAmount())
                .couponCode(b.getCouponCode())
                .couponAmount(b.getCouponAmount())
                .extraGuestAmount(b.getExtraGuestAmount())
                .extraBedAmount(b.getExtraBedAmount())
                .cleaningFee(b.getCleaningFee())
                .serviceFee(b.getServiceFee())
                .platformFee(b.getPlatformFee())
                .taxAmount(b.getTaxAmount())
                .securityDeposit(b.getSecurityDeposit())
                .total(b.getTotalAmount())
                .totalPayableWithDeposit(b.getTotalAmount().add(b.getSecurityDeposit()))
                .build();
        return HotelBookingResponse.builder()
                .id(b.getId())
                .userId(b.getUserId())
                .hotelId(b.getHotelId())
                .hotelName(hotelName)
                .roomId(b.getRoomId())
                .roomName(roomName)
                .status(b.getStatus())
                .checkIn(b.getCheckIn())
                .checkOut(b.getCheckOut())
                .nights(b.getNights())
                .roomsCount(b.getRoomsCount())
                .guestCount(b.getGuestCount())
                .extraBeds(b.getExtraBeds())
                .guestName(b.getGuestName())
                .guestEmail(b.getGuestEmail())
                .notes(b.getNotes())
                .currency(b.getCurrency())
                .pricing(pricing)
                .confirmedAt(b.getConfirmedAt())
                .cancelledAt(b.getCancelledAt())
                .cancellationReason(b.getCancellationReason())
                .checkedInAt(b.getCheckedInAt())
                .checkedOutAt(b.getCheckedOutAt())
                .holdExpiresAt(b.getHoldExpiresAt())
                .createdAt(b.getCreatedAt())
                .build();
    }

    public HotelBookingResponse toBooking(HotelBooking b, String hotelName, String roomName,
                                          com.explorenext.booking.finance.dto.response.PaymentCheckoutDetails checkout) {
        return toBooking(b, hotelName, roomName).toBuilder().checkout(checkout).build();
    }
}
