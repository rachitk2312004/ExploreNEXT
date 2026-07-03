package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Per-day bed availability calendar for a dorm over a date window. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HostelBedCalendarResponse {
    private UUID dormId;
    private String dormName;
    private int totalBeds;
    private LocalDate from;
    private LocalDate to;
    private List<HostelBedResponse> beds;
    private List<Day> days;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Day {
        private LocalDate date;
        private int totalBeds;
        private int bookedBeds;
        private int maintenanceBeds;
        private int availableBeds;
        private boolean past;
        private BigDecimal price;
        private String rateType;
    }
}
