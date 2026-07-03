package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecurringTripRequest {
    private List<Integer> daysOfWeek;
    @Size(max = 5)
    private String departureTime;
    private LocalDate untilDate;
}
