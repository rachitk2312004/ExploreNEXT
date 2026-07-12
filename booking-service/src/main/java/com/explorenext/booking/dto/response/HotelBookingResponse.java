package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.HotelBookingStatus;
import com.explorenext.booking.finance.dto.response.PaymentCheckoutDetails;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class HotelBookingResponse {
    private UUID id;
    private UUID userId;
    private UUID hotelId;
    private String hotelName;
    private UUID roomId;
    private String roomName;
    private HotelBookingStatus status;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int nights;
    private int roomsCount;
    private int guestCount;
    private int extraBeds;
    private String guestName;
    private String guestEmail;
    private String notes;
    private String currency;
    private PriceBreakdownResponse pricing;
    private Instant confirmedAt;
    private Instant cancelledAt;
    private String cancellationReason;
    private Instant checkedInAt;
    private Instant checkedOutAt;
    private Instant holdExpiresAt;
    private Instant createdAt;
    /** Present when payment is required; open provider Checkout with these fields. */
    private PaymentCheckoutDetails checkout;
    private UUID refundId;
    private String refundStatus;
    private BigDecimal refundAmount;
    private String refundPolicyNote;
}
