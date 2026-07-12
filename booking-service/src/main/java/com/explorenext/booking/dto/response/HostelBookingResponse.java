package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.HostelBookingType;
import com.explorenext.booking.enums.HostelGenderPolicy;
import com.explorenext.booking.enums.HotelBookingStatus;
import com.explorenext.booking.finance.dto.response.PaymentCheckoutDetails;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class HostelBookingResponse {
    private UUID id;
    private UUID userId;
    private UUID hostelId;
    private String hostelName;
    private HostelBookingType bookingType;
    private UUID dormId;
    private String dormName;
    private UUID privateRoomId;
    private String privateRoomName;
    private List<UUID> bedIds;
    private int bedsCount;
    private int roomsCount;
    private HostelGenderPolicy guestGender;
    private HotelBookingStatus status;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int nights;
    private int guestCount;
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
    private PaymentCheckoutDetails checkout;
    private UUID refundId;
    private String refundStatus;
    private BigDecimal refundAmount;
    private String refundPolicyNote;
}
