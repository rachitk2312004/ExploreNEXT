package com.explorenext.booking.dto.request;

import lombok.*;

/** Toggle a driver's current availability for new rides. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DriverAvailabilityRequest {
    private boolean available;
}
