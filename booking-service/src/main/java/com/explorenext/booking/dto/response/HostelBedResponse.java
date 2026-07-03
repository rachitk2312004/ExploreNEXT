package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.BedStatus;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HostelBedResponse {
    private UUID id;
    private UUID dormId;
    private String label;
    private BedStatus status;
    /** Effective nightly price (per-bed override or dorm price-per-bed). */
    private BigDecimal price;
}
