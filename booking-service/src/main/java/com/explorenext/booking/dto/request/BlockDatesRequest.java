package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

/** Block / maintenance request for a room over an inclusive date range. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlockDatesRequest {
    @NotNull
    private LocalDate from;
    @NotNull
    private LocalDate to;
    @Size(max = 255)
    private String reason;
    /** When true, marks the dates as maintenance (also fully blocked). */
    private boolean maintenance = false;
}
