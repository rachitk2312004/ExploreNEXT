package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.*;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BusMapper {
    private final HotelMapper hotelMapper;
    private final BusSeatLayoutHelper seatLayoutHelper;

    public BusOperatorResponse toOperator(BusOperator o, List<PropertyImage> images,
                                          long busCount, long routeCount,
                                          Double averageRating, long reviewCount) {
        return BusOperatorResponse.builder()
                .id(o.getId())
                .partnerId(o.getPartner().getId())
                .name(o.getName())
                .description(o.getDescription())
                .operatingRegions(hotelMapper.csvToList(o.getOperatingRegions()))
                .baseRegion(o.getBaseRegion())
                .country(o.getCountry())
                .contactNumber(o.getContactNumber())
                .contactEmail(o.getContactEmail())
                .gstNumber(o.getGstNumber())
                .licenseNumber(o.getLicenseNumber())
                .insuranceNumber(o.getInsuranceNumber())
                .currency(o.getCurrency())
                .baseFare(o.getBaseFare())
                .perKmRate(o.getPerKmRate())
                .weekendSurchargePercent(o.getWeekendSurchargePercent())
                .seasonalMultiplier(o.getSeasonalMultiplier())
                .platformFeePercent(o.getPlatformFeePercent())
                .gstPercent(o.getGstPercent())
                .coverImageUrl(o.getCoverImageUrl())
                .status(o.getStatus())
                .featured(o.isFeatured())
                .moderationNote(o.getModerationNote())
                .busCount(busCount)
                .routeCount(routeCount)
                .averageRating(averageRating)
                .reviewCount(reviewCount)
                .images(images == null ? List.of() : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .createdAt(o.getCreatedAt())
                .updatedAt(o.getUpdatedAt())
                .build();
    }

    public BusResponse toBus(Bus b, List<PropertyImage> images, Set<String> booked) {
        return BusResponse.builder()
                .id(b.getId())
                .operatorId(b.getOperator().getId())
                .name(b.getName())
                .registrationNumber(b.getRegistrationNumber())
                .busType(b.getBusType())
                .capacity(b.getCapacity())
                .amenities(hotelMapper.csvToList(b.getAmenities()))
                .layoutType(b.getLayoutType())
                .seats(seatLayoutHelper.parse(b.getSeatLayoutJson(), booked))
                .status(b.getStatus())
                .visible(b.isVisible())
                .coverImageUrl(b.getCoverImageUrl())
                .images(images == null ? List.of() : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .createdAt(b.getCreatedAt())
                .build();
    }

    public BusRouteResponse toRoute(BusRoute r) {
        return BusRouteResponse.builder()
                .id(r.getId())
                .operatorId(r.getOperator().getId())
                .name(r.getName())
                .origin(r.getOrigin())
                .destination(r.getDestination())
                .originLat(r.getOriginLat())
                .originLng(r.getOriginLng())
                .destinationLat(r.getDestinationLat())
                .destinationLng(r.getDestinationLng())
                .intermediateStops(seatLayoutHelper.parseStops(r.getIntermediateStops()))
                .distanceKm(r.getDistanceKm())
                .durationMinutes(r.getDurationMinutes())
                .frequency(r.getFrequency())
                .active(r.isActive())
                .createdAt(r.getCreatedAt())
                .build();
    }

    public BusTripResponse toTrip(BusTrip t) {
        BusRoute r = t.getRoute();
        Bus b = t.getBus();
        return BusTripResponse.builder()
                .id(t.getId())
                .routeId(r.getId())
                .busId(b.getId())
                .operatorId(t.getOperator().getId())
                .operatorName(t.getOperator().getName())
                .routeName(r.getName() != null ? r.getName() : r.getOrigin() + " → " + r.getDestination())
                .origin(r.getOrigin())
                .destination(r.getDestination())
                .busName(b.getName())
                .busType(b.getBusType())
                .amenities(hotelMapper.csvToList(b.getAmenities()))
                .departureAt(t.getDepartureAt())
                .arrivalAt(t.getArrivalAt())
                .baseFare(t.getBaseFare())
                .sleeperFare(t.getSleeperFare())
                .seaterFare(t.getSeaterFare())
                .totalSeats(t.getTotalSeats())
                .availableSeats(t.getAvailableSeats())
                .status(t.getStatus())
                .recurringGroupId(t.getRecurringGroupId())
                .createdAt(t.getCreatedAt())
                .build();
    }

    public BusBookingResponse toBooking(BusBooking b, List<BusBookingSeat> seats) {
        BusTrip t = b.getTrip();
        BusRoute r = t.getRoute();
        return BusBookingResponse.builder()
                .id(b.getId())
                .tripId(t.getId())
                .operatorId(b.getOperator().getId())
                .operatorName(b.getOperator().getName())
                .origin(r.getOrigin())
                .destination(r.getDestination())
                .departureAt(t.getDepartureAt())
                .arrivalAt(t.getArrivalAt())
                .status(b.getStatus())
                .boardingPoint(b.getBoardingPoint())
                .droppingPoint(b.getDroppingPoint())
                .passengerCount(b.getPassengerCount())
                .currency(b.getCurrency())
                .baseFare(b.getBaseFare())
                .distanceFare(b.getDistanceFare())
                .seatClassSurcharge(b.getSeatClassSurcharge())
                .weekendSurcharge(b.getWeekendSurcharge())
                .seasonalSurcharge(b.getSeasonalSurcharge())
                .fareSubtotal(b.getFareSubtotal())
                .couponCode(b.getCouponCode())
                .couponAmount(b.getCouponAmount())
                .platformFee(b.getPlatformFee())
                .taxAmount(b.getTaxAmount())
                .totalAmount(b.getTotalAmount())
                .guestName(b.getGuestName())
                .guestPhone(b.getGuestPhone())
                .notes(b.getNotes())
                .seats(seats.stream().map(s -> BookedSeatResponse.builder()
                        .seatNumber(s.getSeatNumber())
                        .seatClass(s.getSeatClass())
                        .passengerName(s.getPassengerName())
                        .build()).collect(Collectors.toList()))
                .confirmedAt(b.getConfirmedAt())
                .boardedAt(b.getBoardedAt())
                .completedAt(b.getCompletedAt())
                .cancelledAt(b.getCancelledAt())
                .createdAt(b.getCreatedAt())
                .build();
    }

    public BusFareQuoteResponse toFareQuote(FareBreakdownResponse fare, java.math.BigDecimal seatBase,
                                            java.math.BigDecimal distanceFare, java.math.BigDecimal seatClassSurcharge,
                                            java.math.BigDecimal weekend, java.math.BigDecimal seasonal,
                                            List<SeatFareLineResponse> lines) {
        return BusFareQuoteResponse.builder()
                .currency(fare.getCurrency())
                .baseFare(seatBase)
                .distanceFare(distanceFare)
                .seatClassSurcharge(seatClassSurcharge)
                .weekendSurcharge(weekend)
                .seasonalSurcharge(seasonal)
                .fareSubtotal(fare.getFareSubtotal())
                .couponCode(fare.getCouponCode())
                .couponAmount(fare.getCouponAmount())
                .platformFee(fare.getPlatformFee())
                .taxAmount(fare.getTaxAmount())
                .total(fare.getTotal())
                .seatLines(lines)
                .build();
    }
}
