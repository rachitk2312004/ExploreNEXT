package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Maps hostel entities to API DTOs. Reuses {@link HotelMapper} for CSV/image helpers. */
@Component
@RequiredArgsConstructor
public class HostelMapper {
    private final HotelMapper hotelMapper;

    public HostelBedResponse toBed(HostelBed bed, BigDecimal dormPrice) {
        BigDecimal price = bed.getPrice() != null ? bed.getPrice() : dormPrice;
        return HostelBedResponse.builder()
                .id(bed.getId())
                .dormId(bed.getDorm() != null ? bed.getDorm().getId() : null)
                .label(bed.getLabel())
                .status(bed.getStatus())
                .price(price)
                .build();
    }

    public HostelDormResponse toDorm(HostelDorm d, List<HostelBed> beds) {
        List<HostelBedResponse> bedDtos = beds == null ? List.of()
                : beds.stream().map(b -> toBed(b, d.getPricePerBed())).collect(Collectors.toList());
        return HostelDormResponse.builder()
                .id(d.getId())
                .hostelId(d.getHostel() != null ? d.getHostel().getId() : null)
                .name(d.getName())
                .description(d.getDescription())
                .genderPolicy(d.getGenderPolicy())
                .capacity(d.getCapacity())
                .pricePerBed(d.getPricePerBed())
                .weekendPrice(d.getWeekendPrice())
                .seasonalPrice(d.getSeasonalPrice())
                .discountPercent(d.getDiscountPercent())
                .currency(d.getCurrency())
                .minStayNights(d.getMinStayNights())
                .maxStayNights(d.getMaxStayNights())
                .amenities(hotelMapper.csvToList(d.getAmenities()))
                .active(d.isActive())
                .visible(d.isVisible())
                .bedCount(bedDtos.size())
                .beds(bedDtos)
                .build();
    }

    public HostelPrivateRoomResponse toPrivateRoom(HostelPrivateRoom r, List<PropertyImage> images) {
        return HostelPrivateRoomResponse.builder()
                .id(r.getId())
                .hostelId(r.getHostel() != null ? r.getHostel().getId() : null)
                .name(r.getName())
                .description(r.getDescription())
                .roomType(r.getRoomType())
                .maxGuests(r.getMaxGuests())
                .basePrice(r.getBasePrice())
                .weekendPrice(r.getWeekendPrice())
                .seasonalPrice(r.getSeasonalPrice())
                .discountPercent(r.getDiscountPercent())
                .currency(r.getCurrency())
                .minStayNights(r.getMinStayNights())
                .maxStayNights(r.getMaxStayNights())
                .amenities(hotelMapper.csvToList(r.getAmenities()))
                .quantity(r.getQuantity())
                .availableQuantity(r.getAvailableQuantity())
                .active(r.isActive())
                .visible(r.isVisible())
                .images(images == null ? List.of() : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .build();
    }

    public HostelResponse toHostel(Hostel h, List<PropertyImage> images, List<HostelDormResponse> dorms,
                                   List<HostelPrivateRoomResponse> privateRooms, Double averageRating, long reviewCount) {
        int bedCount = dorms == null ? 0 : dorms.stream().mapToInt(HostelDormResponse::getBedCount).sum();
        return HostelResponse.builder()
                .id(h.getId())
                .partnerId(h.getPartner().getId())
                .name(h.getName())
                .description(h.getDescription())
                .genderPolicy(h.getGenderPolicy())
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
                .receptionHours(h.getReceptionHours())
                .checkInTime(h.getCheckInTime())
                .checkOutTime(h.getCheckOutTime())
                .cancellationPolicy(h.getCancellationPolicy())
                .houseRules(h.getHouseRules())
                .amenities(hotelMapper.csvToList(h.getAmenities()))
                .coverImageUrl(h.getCoverImageUrl())
                .status(h.getStatus())
                .featured(h.isFeatured())
                .moderationNote(h.getModerationNote())
                .dormCount(dorms == null ? 0 : dorms.size())
                .privateRoomCount(privateRooms == null ? 0 : privateRooms.size())
                .bedCount(bedCount)
                .averageRating(averageRating)
                .reviewCount(reviewCount)
                .images(images == null ? List.of() : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .dorms(dorms == null ? List.of() : dorms)
                .privateRooms(privateRooms == null ? List.of() : privateRooms)
                .createdAt(h.getCreatedAt())
                .updatedAt(h.getUpdatedAt())
                .build();
    }

    public HostelBookingResponse toBooking(HostelBooking b, String hostelName, String dormName, String privateRoomName) {
        PriceBreakdownResponse pricing = PriceBreakdownResponse.builder()
                .currency(b.getCurrency())
                .nights(b.getNights())
                .rooms(b.getRoomsCount())
                .guests(b.getGuestCount())
                .roomSubtotal(b.getRoomSubtotal())
                .discountAmount(b.getDiscountAmount())
                .couponCode(b.getCouponCode())
                .couponAmount(b.getCouponAmount())
                .serviceFee(b.getServiceFee())
                .platformFee(b.getPlatformFee())
                .taxAmount(b.getTaxAmount())
                .securityDeposit(b.getSecurityDeposit())
                .total(b.getTotalAmount())
                .totalPayableWithDeposit(b.getTotalAmount().add(b.getSecurityDeposit()))
                .build();
        return HostelBookingResponse.builder()
                .id(b.getId())
                .userId(b.getUserId())
                .hostelId(b.getHostelId())
                .hostelName(hostelName)
                .bookingType(b.getBookingType())
                .dormId(b.getDormId())
                .dormName(dormName)
                .privateRoomId(b.getPrivateRoomId())
                .privateRoomName(privateRoomName)
                .bedIds(parseUuids(b.getBedIds()))
                .bedsCount(b.getBedsCount())
                .roomsCount(b.getRoomsCount())
                .guestGender(b.getGuestGender())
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

    public List<UUID> parseUuids(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(UUID::fromString)
                .collect(Collectors.toList());
    }
}
