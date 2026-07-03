package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import com.explorenext.booking.transport.rental.Inspection;
import com.explorenext.booking.transport.rental.RentalType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CarMapper {
    private final HotelMapper hotelMapper;
    private final ObjectMapper objectMapper;

    public CarOperatorResponse toOperator(CarRentalOperator o, List<PropertyImage> images,
                                          long carCount, Double avg, long reviewCount) {
        return CarOperatorResponse.builder()
                .id(o.getId()).partnerId(o.getPartner().getId()).name(o.getName()).description(o.getDescription())
                .operatingCities(hotelMapper.csvToList(o.getOperatingCities()))
                .baseCity(o.getBaseCity()).country(o.getCountry()).businessHours(o.getBusinessHours())
                .contactNumber(o.getContactNumber()).contactEmail(o.getContactEmail())
                .gstNumber(o.getGstNumber()).licenseNumber(o.getLicenseNumber()).insuranceNumber(o.getInsuranceNumber())
                .currency(o.getCurrency()).fuelPolicy(o.getFuelPolicy() == null ? null : o.getFuelPolicy().name())
                .hourlyRate(o.getHourlyRate()).dailyRate(o.getDailyRate()).weeklyRate(o.getWeeklyRate()).monthlyRate(o.getMonthlyRate())
                .weekendSurchargePercent(o.getWeekendSurchargePercent()).seasonalMultiplier(o.getSeasonalMultiplier())
                .airportPickupSurcharge(o.getAirportPickupSurcharge()).airportReturnSurcharge(o.getAirportReturnSurcharge())
                .insuranceFeeFlat(o.getInsuranceFeeFlat())
                .depositAmount(o.getDepositAmount()).depositPercent(o.getDepositPercent())
                .lateFeePerHour(o.getLateFeePerHour()).damageFeeFlat(o.getDamageFeeFlat())
                .includedKmPerDay(o.getIncludedKmPerDay()).extraKmRate(o.getExtraKmRate())
                .platformFeePercent(o.getPlatformFeePercent()).gstPercent(o.getGstPercent())
                .coverImageUrl(o.getCoverImageUrl()).status(o.getStatus()).featured(o.isFeatured())
                .moderationNote(o.getModerationNote()).carCount(carCount)
                .averageRating(avg).reviewCount(reviewCount)
                .images(images == null ? List.of() : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .createdAt(o.getCreatedAt()).updatedAt(o.getUpdatedAt())
                .build();
    }

    public CarResponse toCar(Car c, List<PropertyImage> images) {
        return CarResponse.builder()
                .id(c.getId()).operatorId(c.getOperator().getId()).name(c.getName())
                .brand(c.getBrand()).model(c.getModel()).year(c.getYear())
                .registrationNumber(c.getRegistrationNumber()).category(c.getCategory())
                .fuelType(c.getFuelType()).transmission(c.getTransmission())
                .seats(c.getSeats()).doors(c.getDoors()).luggageCapacity(c.getLuggageCapacity())
                .airConditioning(c.isAirConditioning()).gps(c.isGps()).bluetooth(c.isBluetooth()).childSeat(c.isChildSeat())
                .color(c.getColor())
                .hourlyRate(c.getHourlyRate()).dailyRate(c.getDailyRate()).weeklyRate(c.getWeeklyRate()).monthlyRate(c.getMonthlyRate())
                .status(c.getStatus()).visible(c.isVisible()).maintenanceUntil(c.getMaintenanceUntil())
                .coverImageUrl(c.getCoverImageUrl())
                .images(images == null ? List.of() : images.stream().map(hotelMapper::toImage).collect(Collectors.toList()))
                .createdAt(c.getCreatedAt())
                .build();
    }

    public CarBookingResponse toBooking(CarBooking b) {
        return CarBookingResponse.builder()
                .id(b.getId()).carId(b.getCar().getId()).operatorId(b.getOperator().getId())
                .operatorName(b.getOperator().getName()).carName(b.getCar().getName())
                .pickupLocation(b.getPickupLocation()).dropoffLocation(b.getDropoffLocation())
                .airportPickup(b.isAirportPickup()).airportReturn(b.isAirportReturn())
                .rentalType(b.getRentalType()).status(b.getStatus())
                .pickupAt(b.getPickupAt()).returnAt(b.getReturnAt()).actualReturnAt(b.getActualReturnAt())
                .currency(b.getCurrency()).baseRental(b.getBaseRental())
                .weekendSurcharge(b.getWeekendSurcharge()).seasonalSurcharge(b.getSeasonalSurcharge())
                .airportSurcharge(b.getAirportSurcharge()).insuranceAmount(b.getInsuranceAmount())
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

    public CarFareQuoteResponse toFareQuote(FareBreakdownResponse fare, RentalType type,
                                            java.math.BigDecimal base, java.math.BigDecimal weekend,
                                            java.math.BigDecimal seasonal, java.math.BigDecimal airport,
                                            java.math.BigDecimal insurance, java.math.BigDecimal extraKm,
                                            java.math.BigDecimal deposit) {
        return CarFareQuoteResponse.builder()
                .currency(fare.getCurrency()).rentalType(type)
                .baseRental(base).weekendSurcharge(weekend).seasonalSurcharge(seasonal)
                .airportSurcharge(airport).insuranceAmount(insurance).extraKmCharge(extraKm)
                .fareSubtotal(fare.getFareSubtotal()).couponCode(fare.getCouponCode()).couponAmount(fare.getCouponAmount())
                .platformFee(fare.getPlatformFee()).taxAmount(fare.getTaxAmount())
                .depositAmount(deposit).total(fare.getTotal().add(deposit))
                .build();
    }

    public String toJson(Inspection i) {
        try { return objectMapper.writeValueAsString(i); } catch (JsonProcessingException e) { return null; }
    }
}
