package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.HouseBookingResponse;
import com.explorenext.booking.dto.response.HouseResponse;
import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.dto.response.PropertyImageResponse;
import com.explorenext.booking.entity.House;
import com.explorenext.booking.entity.HouseBooking;
import com.explorenext.booking.entity.PropertyImage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/** Maps house entities to API DTOs. Reuses {@link HotelMapper} CSV/image helpers. */
@Component
@RequiredArgsConstructor
public class HouseMapper {
    private final HotelMapper hotelMapper;

    public HouseResponse toHouse(House h, List<PropertyImage> images, Double averageRating, long reviewCount) {
        return HouseResponse.builder()
                .id(h.getId())
                .partnerId(h.getPartner().getId())
                .name(h.getName())
                .description(h.getDescription())
                .houseType(h.getHouseType())
                .bedrooms(h.getBedrooms())
                .bathrooms(h.getBathrooms())
                .beds(h.getBeds())
                .maxGuests(h.getMaxGuests())
                .baseGuests(h.getBaseGuests())
                .kitchen(h.isKitchen())
                .parking(h.isParking())
                .wifi(h.isWifi())
                .airConditioning(h.isAirConditioning())
                .petFriendly(h.isPetFriendly())
                .houseRules(h.getHouseRules())
                .amenities(hotelMapper.csvToList(h.getAmenities()))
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
                .checkInTime(h.getCheckInTime())
                .checkOutTime(h.getCheckOutTime())
                .cancellationPolicy(h.getCancellationPolicy())
                .basePrice(h.getBasePrice())
                .weekendPrice(h.getWeekendPrice())
                .cleaningFee(h.getCleaningFee())
                .securityDeposit(h.getSecurityDeposit())
                .extraGuestFee(h.getExtraGuestFee())
                .discountPercent(h.getDiscountPercent())
                .currency(h.getCurrency())
                .minStayNights(h.getMinStayNights())
                .maxStayNights(h.getMaxStayNights())
                .instantBook(h.isInstantBook())
                .coverImageUrl(h.getCoverImageUrl())
                .status(h.getStatus())
                .featured(h.isFeatured())
                .moderationNote(h.getModerationNote())
                .averageRating(averageRating)
                .reviewCount(reviewCount)
                .images(images == null ? List.of()
                        : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .createdAt(h.getCreatedAt())
                .updatedAt(h.getUpdatedAt())
                .build();
    }

    public HouseBookingResponse toBooking(HouseBooking b, String houseName) {
        BigDecimal deposit = b.getSecurityDeposit() == null ? BigDecimal.ZERO : b.getSecurityDeposit();
        PriceBreakdownResponse pricing = PriceBreakdownResponse.builder()
                .currency(b.getCurrency())
                .nights(b.getNights())
                .rooms(1)
                .guests(b.getGuestCount())
                .roomSubtotal(b.getRoomSubtotal())
                .discountAmount(b.getDiscountAmount())
                .couponCode(b.getCouponCode())
                .couponAmount(b.getCouponAmount())
                .extraGuestAmount(b.getExtraGuestAmount())
                .cleaningFee(b.getCleaningFee())
                .serviceFee(b.getServiceFee())
                .platformFee(b.getPlatformFee())
                .taxAmount(b.getTaxAmount())
                .securityDeposit(deposit)
                .total(b.getTotalAmount())
                .totalPayableWithDeposit(b.getTotalAmount().add(deposit))
                .build();
        return HouseBookingResponse.builder()
                .id(b.getId())
                .userId(b.getUserId())
                .houseId(b.getHouseId())
                .houseName(houseName)
                .status(b.getStatus())
                .checkIn(b.getCheckIn())
                .checkOut(b.getCheckOut())
                .nights(b.getNights())
                .guestCount(b.getGuestCount())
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

    public List<PropertyImageResponse> toImages(List<PropertyImage> images) {
        return images == null ? List.of()
                : images.stream().map(hotelMapper::toImage).collect(Collectors.toList());
    }
}
