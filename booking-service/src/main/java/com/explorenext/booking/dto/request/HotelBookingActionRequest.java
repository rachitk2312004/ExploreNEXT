package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;

/** Optional reason/note for a booking lifecycle action (cancel, etc.). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelBookingActionRequest {
    @Size(max = 1000)
    private String reason;
}
