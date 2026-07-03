package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.BedStatus;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

/** Create / update payload for a single dorm bed. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelBedUpsertRequest {
    @NotBlank
    @Size(max = 120)
    private String label;
    private BedStatus status;
    @DecimalMin("0.0")
    private BigDecimal price;
}
