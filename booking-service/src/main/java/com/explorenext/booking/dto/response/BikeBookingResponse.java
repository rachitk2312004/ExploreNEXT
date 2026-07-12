package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.BikeBookingStatus;
import com.explorenext.booking.finance.dto.response.PaymentCheckoutDetails;
import com.explorenext.booking.transport.rental.RentalType;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data @Builder(toBuilder = true) @NoArgsConstructor @AllArgsConstructor
public class BikeBookingResponse {
    private UUID id, bikeId, operatorId;
    private String operatorName, bikeName, pickupLocation, returnLocation;
    private RentalType rentalType;
    private BikeBookingStatus status;
    private Instant pickupAt, returnAt, actualReturnAt;
    private String currency;
    private BigDecimal baseRental, weekendSurcharge, seasonalSurcharge, extraKmCharge;
    private BigDecimal fareSubtotal, couponAmount, platformFee, taxAmount;
    private BigDecimal depositAmount, lateFee, damageFee, fuelCharge, totalAmount;
    private String couponCode, guestName, guestPhone, notes, damageNotes;
    private Integer odometerPickup, odometerReturn;
    private String fuelLevelPickup, fuelLevelReturn;
    private Instant confirmedAt, pickedUpAt, returnedAt, cancelledAt, createdAt;
    private PaymentCheckoutDetails checkout;
    private UUID refundId;
    private String refundStatus;
    private BigDecimal refundAmount;
    private String refundPolicyNote;
}
