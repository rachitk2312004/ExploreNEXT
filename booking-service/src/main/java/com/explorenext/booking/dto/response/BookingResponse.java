package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.BookingStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class BookingResponse {
    private UUID id;
    private BookingStatus status;
    private BigDecimal totalAmount;
    private String currency;
    private Instant checkIn;
    private Instant checkOut;
    private int guestCount;
    private String notes;
    private Instant confirmedAt;
    private Instant cancelledAt;
    private Instant checkedInAt;
    private Instant checkedOutAt;
    private UUID guestUserId;
    private String guestName;
    private String guestEmail;
    private List<BookingItemResponse> items;
}
