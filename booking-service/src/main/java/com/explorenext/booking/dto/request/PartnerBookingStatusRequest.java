package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.BookingStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PartnerBookingStatusRequest {
    @NotNull
    private BookingStatus status;
    private String reason;
}
