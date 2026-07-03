package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;
import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BikeReturnRequest {
    private InspectionRequest inspection;
    private Integer extraKm;
    private BigDecimal damageFee;
    @Size(max = 2000) private String damageNotes;
}
