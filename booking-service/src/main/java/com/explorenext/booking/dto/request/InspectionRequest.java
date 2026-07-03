package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class InspectionRequest {
    private Integer odometer;
    @Size(max = 20) private String fuelLevel;
    @Size(max = 2000) private String damageNotes;
    private List<String> photoUrls;
    @Size(max = 2000) private String inspectorNotes;
}
