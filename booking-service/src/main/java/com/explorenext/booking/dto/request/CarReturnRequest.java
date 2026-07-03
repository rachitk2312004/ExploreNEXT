package com.explorenext.booking.dto.request;

import lombok.*;
import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarReturnRequest {
    private InspectionRequest inspection;
    private Long extraKm;
    private BigDecimal damageFee;
    private String damageNotes;
}
