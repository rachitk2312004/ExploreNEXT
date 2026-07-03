package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.BusFleetStatus;
import com.explorenext.booking.enums.BusType;
import com.explorenext.booking.enums.SeatLayoutType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusUpsertRequest {
    @NotBlank @Size(max = 255)
    private String name;
    @NotBlank @Size(max = 64)
    private String registrationNumber;
    private BusType busType;
    @Min(1) @Max(100)
    private int capacity;
    private List<String> amenities;
    private SeatLayoutType layoutType;
    private List<SeatDefinitionRequest> seats;
    private BusFleetStatus status;
    private Boolean visible;
    @Size(max = 1000)
    private String coverImageUrl;
}
