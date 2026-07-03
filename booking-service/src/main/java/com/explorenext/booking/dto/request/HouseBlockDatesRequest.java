package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

/** Block / cleaning / maintenance request for a house over an inclusive date range. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HouseBlockDatesRequest {
    @NotNull
    private LocalDate from;
    @NotNull
    private LocalDate to;
    @Size(max = 255)
    private String reason;
    /** Marks the dates as a cleaning/turnover block. */
    private boolean cleaning = false;
    /** Marks the dates as a maintenance block. */
    private boolean maintenance = false;
}
