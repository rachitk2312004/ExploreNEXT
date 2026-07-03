package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Per-day availability calendar for a room over a date window. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomAvailabilityResponse {
    private UUID roomId;
    private String roomName;
    private int totalQuantity;
    private LocalDate from;
    private LocalDate to;
    private List<Day> days;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Day {
        private LocalDate date;
        private int totalUnits;
        private int bookedUnits;
        private int availableUnits;
        private boolean blocked;
        private boolean maintenance;
        private boolean past;
        private BigDecimal price;
        private String rateType;
    }
}
