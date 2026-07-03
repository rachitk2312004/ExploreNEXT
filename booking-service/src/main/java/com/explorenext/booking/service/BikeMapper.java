package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.explorenext.booking.transport.rental.Inspection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BikeMapper {
    private final HotelMapper hotelMapper;
    private final ObjectMapper objectMapper;

    public BikeOperatorResponse toOperator(BikeRentalOperator o, List<PropertyImage> images,
                                           long bikeCount, Double avg, long reviewCount) {
        return BikeOperatorResponse.builder()
                .id(o.getId()).partnerId(o.getPartner().getId()).name(o.getName()).description(o.getDescription())
                .operatingLocations(hotelMapper.csvToList(o.getOperatingLocations()))
                .baseCity(o.getBaseCity()).country(o.getCountry()).businessHours(o.getBusinessHours())
                .contactNumber(o.getContactNumber()).contactEmail(o.getContactEmail())
                .gstNumber(o.getGstNumber()).licenseNumber(o.getLicenseNumber()).insuranceNumber(o.getInsuranceNumber())
                .currency(o.getCurrency()).fuelPolicy(o.getFuelPolicy() == null ? null : o.getFuelPolicy().name())
                .hourlyRate(o.getHourlyRate()).halfDayRate(o.getHalfDayRate()).fullDayRate(o.getFullDayRate())
                .weeklyRate(o.getWeeklyRate()).monthlyRate(o.getMonthlyRate())
                .weekendSurchargePercent(o.getWeekendSurchargePercent()).seasonalMultiplier(o.getSeasonalMultiplier())
                .depositAmount(o.getDepositAmount()).depositPercent(o.getDepositPercent())
                .lateFeePerHour(o.getLateFeePerHour()).damageFeeFlat(o.getDamageFeeFlat())
                .includedKmPerDay(o.getIncludedKmPerDay()).extraKmRate(o.getExtraKmRate())
                .platformFeePercent(o.getPlatformFeePercent()).gstPercent(o.getGstPercent())
                .coverImageUrl(o.getCoverImageUrl()).status(o.getStatus()).featured(o.isFeatured())
                .moderationNote(o.getModerationNote()).bikeCount(bikeCount)
                .averageRating(avg).reviewCount(reviewCount)
                .images(images == null ? List.of() : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .createdAt(o.getCreatedAt()).updatedAt(o.getUpdatedAt())
                .build();
    }

    public BikeResponse toBike(Bike b, List<PropertyImage> images) {
        return BikeResponse.builder()
                .id(b.getId()).operatorId(b.getOperator().getId()).name(b.getName())
                .brand(b.getBrand()).model(b.getModel()).year(b.getYear())
                .registrationNumber(b.getRegistrationNumber()).category(b.getCategory())
                .engineCc(b.getEngineCc()).fuelType(b.getFuelType()).transmission(b.getTransmission())
                .helmetIncluded(b.isHelmetIncluded()).topBox(b.isTopBox()).mobileHolder(b.isMobileHolder()).abs(b.isAbs())
                .mileage(b.getMileage()).color(b.getColor())
                .hourlyRate(b.getHourlyRate()).halfDayRate(b.getHalfDayRate()).fullDayRate(b.getFullDayRate())
                .weeklyRate(b.getWeeklyRate()).monthlyRate(b.getMonthlyRate())
                .status(b.getStatus()).visible(b.isVisible()).maintenanceUntil(b.getMaintenanceUntil())
                .coverImageUrl(b.getCoverImageUrl())
                .images(images == null ? List.of() : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .createdAt(b.getCreatedAt())
                .build();
    }

    public BikeBookingResponse toBooking(BikeBooking b) {
        return BikeBookingResponse.builder()
                .id(b.getId()).bikeId(b.getBike().getId()).operatorId(b.getOperator().getId())
                .operatorName(b.getOperator().getName()).bikeName(b.getBike().getName())
                .pickupLocation(b.getPickupLocation()).returnLocation(b.getReturnLocation())
                .rentalType(b.getRentalType()).status(b.getStatus())
                .pickupAt(b.getPickupAt()).returnAt(b.getReturnAt()).actualReturnAt(b.getActualReturnAt())
                .currency(b.getCurrency()).baseRental(b.getBaseRental())
                .weekendSurcharge(b.getWeekendSurcharge()).seasonalSurcharge(b.getSeasonalSurcharge())
                .extraKmCharge(b.getExtraKmCharge()).fareSubtotal(b.getFareSubtotal())
                .couponCode(b.getCouponCode()).couponAmount(b.getCouponAmount())
                .platformFee(b.getPlatformFee()).taxAmount(b.getTaxAmount())
                .depositAmount(b.getDepositAmount()).lateFee(b.getLateFee())
                .damageFee(b.getDamageFee()).fuelCharge(b.getFuelCharge()).totalAmount(b.getTotalAmount())
                .guestName(b.getGuestName()).guestPhone(b.getGuestPhone()).notes(b.getNotes())
                .damageNotes(b.getDamageNotes())
                .odometerPickup(b.getOdometerPickup()).odometerReturn(b.getOdometerReturn())
                .fuelLevelPickup(b.getFuelLevelPickup()).fuelLevelReturn(b.getFuelLevelReturn())
                .confirmedAt(b.getConfirmedAt()).pickedUpAt(b.getPickedUpAt())
                .returnedAt(b.getReturnedAt()).cancelledAt(b.getCancelledAt()).createdAt(b.getCreatedAt())
                .build();
    }

    public BikeFareQuoteResponse toFareQuote(FareBreakdownResponse fare, com.explorenext.booking.transport.rental.RentalType type,
                                             java.math.BigDecimal base, java.math.BigDecimal weekend,
                                             java.math.BigDecimal seasonal, java.math.BigDecimal extraKm,
                                             java.math.BigDecimal deposit) {
        return BikeFareQuoteResponse.builder()
                .currency(fare.getCurrency()).rentalType(type)
                .baseRental(base).weekendSurcharge(weekend).seasonalSurcharge(seasonal).extraKmCharge(extraKm)
                .fareSubtotal(fare.getFareSubtotal()).couponCode(fare.getCouponCode()).couponAmount(fare.getCouponAmount())
                .platformFee(fare.getPlatformFee()).taxAmount(fare.getTaxAmount())
                .depositAmount(deposit).total(fare.getTotal().add(deposit))
                .build();
    }

    public String toJson(Inspection i) {
        try { return objectMapper.writeValueAsString(i); } catch (JsonProcessingException e) { return null; }
    }
}
