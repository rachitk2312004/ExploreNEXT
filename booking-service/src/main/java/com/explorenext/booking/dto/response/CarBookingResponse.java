package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.CarBookingStatus;
import com.explorenext.booking.finance.dto.response.PaymentCheckoutDetails;
import com.explorenext.booking.transport.rental.RentalType;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data @Builder(toBuilder = true) @NoArgsConstructor @AllArgsConstructor
public class CarBookingResponse {
    private UUID id, carId, operatorId;
    private String operatorName, carName;
    private String pickupLocation, dropoffLocation;
    private boolean airportPickup, airportReturn;
    private RentalType rentalType;
    private CarBookingStatus status;
    private Instant pickupAt, returnAt, actualReturnAt;
    private String currency;
    private BigDecimal baseRental, weekendSurcharge, seasonalSurcharge, airportSurcharge, insuranceAmount;
    private BigDecimal extraKmCharge, fareSubtotal, couponAmount, platformFee, taxAmount;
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
