package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.BusBookingStatus;
import com.explorenext.booking.enums.SeatClass;
import com.explorenext.booking.finance.dto.response.PaymentCheckoutDetails;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data @Builder(toBuilder = true) @NoArgsConstructor @AllArgsConstructor
public class BusBookingResponse {
    private UUID id;
    private UUID tripId;
    private UUID operatorId;
    private String operatorName;
    private String origin;
    private String destination;
    private Instant departureAt;
    private Instant arrivalAt;
    private BusBookingStatus status;
    private String boardingPoint;
    private String droppingPoint;
    private int passengerCount;
    private String currency;
    private BigDecimal baseFare;
    private BigDecimal distanceFare;
    private BigDecimal seatClassSurcharge;
    private BigDecimal weekendSurcharge;
    private BigDecimal seasonalSurcharge;
    private BigDecimal fareSubtotal;
    private String couponCode;
    private BigDecimal couponAmount;
    private BigDecimal platformFee;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private String guestName;
    private String guestPhone;
    private String notes;
    private List<BookedSeatResponse> seats;
    private Instant confirmedAt;
    private Instant boardedAt;
    private Instant completedAt;
    private Instant cancelledAt;
    private Instant createdAt;
    private PaymentCheckoutDetails checkout;
    private UUID refundId;
    private String refundStatus;
    private BigDecimal refundAmount;
    private String refundPolicyNote;
}
