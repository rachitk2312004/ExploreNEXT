package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.Driver;
import com.explorenext.booking.entity.TaxiBooking;
import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.entity.Vehicle;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/** Maps taxi entities to API DTOs. Reuses {@link HotelMapper} CSV/image helpers. */
@Component
@RequiredArgsConstructor
public class TaxiMapper {
    private final HotelMapper hotelMapper;

    public TaxiOperatorResponse toOperator(TaxiOperator o, List<PropertyImage> images,
                                           long vehicleCount, long driverCount,
                                           Double averageRating, long reviewCount) {
        return TaxiOperatorResponse.builder()
                .id(o.getId())
                .partnerId(o.getPartner().getId())
                .name(o.getName())
                .description(o.getDescription())
                .operatingCities(hotelMapper.csvToList(o.getOperatingCities()))
                .baseCity(o.getBaseCity())
                .country(o.getCountry())
                .operatingHours(o.getOperatingHours())
                .contactNumber(o.getContactNumber())
                .contactEmail(o.getContactEmail())
                .gstNumber(o.getGstNumber())
                .licenseNumber(o.getLicenseNumber())
                .insuranceNumber(o.getInsuranceNumber())
                .latitude(o.getLatitude())
                .longitude(o.getLongitude())
                .currency(o.getCurrency())
                .nightSurchargePercent(o.getNightSurchargePercent())
                .nightStartHour(o.getNightStartHour())
                .nightEndHour(o.getNightEndHour())
                .airportSurcharge(o.getAirportSurcharge())
                .waitingChargePerMinute(o.getWaitingChargePerMinute())
                .surgeMultiplier(o.getSurgeMultiplier())
                .minimumFare(o.getMinimumFare())
                .instantBook(o.isInstantBook())
                .coverImageUrl(o.getCoverImageUrl())
                .status(o.getStatus())
                .featured(o.isFeatured())
                .moderationNote(o.getModerationNote())
                .vehicleCount(vehicleCount)
                .driverCount(driverCount)
                .averageRating(averageRating)
                .reviewCount(reviewCount)
                .images(images == null ? List.of()
                        : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .createdAt(o.getCreatedAt())
                .updatedAt(o.getUpdatedAt())
                .build();
    }

    public VehicleResponse toVehicle(Vehicle v, List<PropertyImage> images) {
        return VehicleResponse.builder()
                .id(v.getId())
                .operatorId(v.getOperator().getId())
                .name(v.getName())
                .registrationNumber(v.getRegistrationNumber())
                .category(v.getCategory())
                .fuelType(v.getFuelType())
                .transmission(v.getTransmission())
                .seats(v.getSeats())
                .luggageCapacity(v.getLuggageCapacity())
                .airConditioning(v.isAirConditioning())
                .color(v.getColor())
                .baseFare(v.getBaseFare())
                .perKmRate(v.getPerKmRate())
                .perMinuteRate(v.getPerMinuteRate())
                .status(v.getStatus())
                .visible(v.isVisible())
                .coverImageUrl(v.getCoverImageUrl())
                .images(images == null ? List.of()
                        : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .createdAt(v.getCreatedAt())
                .updatedAt(v.getUpdatedAt())
                .build();
    }

    public DriverResponse toDriver(Driver d, String assignedVehicleName) {
        return DriverResponse.builder()
                .id(d.getId())
                .operatorId(d.getOperator().getId())
                .name(d.getName())
                .licenseNumber(d.getLicenseNumber())
                .phone(d.getPhone())
                .languages(hotelMapper.csvToList(d.getLanguages()))
                .experienceYears(d.getExperienceYears())
                .rating(d.getRating())
                .assignedVehicleId(d.getAssignedVehicleId())
                .assignedVehicleName(assignedVehicleName)
                .verificationStatus(d.getVerificationStatus())
                .available(d.isAvailable())
                .active(d.isActive())
                .photoUrl(d.getPhotoUrl())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .build();
    }

    public TaxiBookingResponse toBooking(TaxiBooking b, String operatorName, Vehicle vehicle, Driver driver) {
        return TaxiBookingResponse.builder()
                .id(b.getId())
                .userId(b.getUserId())
                .operatorId(b.getOperatorId())
                .operatorName(operatorName)
                .vehicleId(b.getVehicleId())
                .vehicleName(vehicle == null ? null : vehicle.getName())
                .vehicleCategory(vehicle == null ? b.getRequestedCategory() : vehicle.getCategory())
                .driverId(b.getDriverId())
                .driverName(driver == null ? null : driver.getName())
                .driverPhone(driver == null ? null : driver.getPhone())
                .serviceType(b.getServiceType())
                .requestedCategory(b.getRequestedCategory())
                .status(b.getStatus())
                .pickupAddress(b.getPickupAddress())
                .pickupLat(b.getPickupLat())
                .pickupLng(b.getPickupLng())
                .destinationAddress(b.getDestinationAddress())
                .destinationLat(b.getDestinationLat())
                .destinationLng(b.getDestinationLng())
                .scheduledAt(b.getScheduledAt())
                .scheduledNow(b.isScheduledNow())
                .passengers(b.getPassengers())
                .rentalHours(b.getRentalHours())
                .estimatedDistanceKm(b.getEstimatedDistanceKm())
                .estimatedDurationMinutes(b.getEstimatedDurationMinutes())
                .currency(b.getCurrency())
                .totalAmount(b.getTotalAmount())
                .fare(fareFrom(b))
                .guestName(b.getGuestName())
                .guestPhone(b.getGuestPhone())
                .notes(b.getNotes())
                .acceptedAt(b.getAcceptedAt())
                .assignedAt(b.getAssignedAt())
                .arrivingAt(b.getArrivingAt())
                .startedAt(b.getStartedAt())
                .completedAt(b.getCompletedAt())
                .cancelledAt(b.getCancelledAt())
                .cancellationReason(b.getCancellationReason())
                .createdAt(b.getCreatedAt())
                .build();
    }

    public FareBreakdownResponse fareFrom(TaxiBooking b) {
        return FareBreakdownResponse.builder()
                .currency(b.getCurrency())
                .distanceKm(b.getEstimatedDistanceKm())
                .durationMinutes(b.getEstimatedDurationMinutes() == null ? 0 : b.getEstimatedDurationMinutes())
                .baseFare(b.getBaseFare())
                .distanceFare(b.getDistanceFare())
                .timeFare(b.getTimeFare())
                .surgeMultiplier(b.getSurgeMultiplier())
                .surgeAmount(b.getSurgeAmount())
                .nightCharge(b.getNightCharge())
                .airportCharge(b.getAirportCharge())
                .waitingCharge(b.getWaitingCharge())
                .tollAmount(b.getTollAmount())
                .fareSubtotal(b.getFareSubtotal())
                .couponCode(b.getCouponCode())
                .couponAmount(b.getCouponAmount())
                .platformFee(b.getPlatformFee())
                .taxAmount(b.getTaxAmount())
                .total(b.getTotalAmount())
                .build();
    }

    public BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
