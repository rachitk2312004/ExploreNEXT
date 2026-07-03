package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Per-day availability calendar for an entire house over a date window. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseCalendarResponse {
    private UUID houseId;
    private String houseName;
    private LocalDate from;
    private LocalDate to;
    private List<Day> days;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Day {
        private LocalDate date;
        private boolean available;
        private boolean booked;
        private boolean blocked;
        private boolean cleaningDay;
        private boolean maintenance;
        private boolean past;
        private BigDecimal price;
        private String rateType;
    }
}
