package com.explorenext.trip.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class GenerateItineraryRequest {
    @Min(1)
    @Max(12)
    private int placesPerDay = 4;
    private boolean respectOpeningHours = true;
    private Double searchRadiusKm = 25.0;
    private List<UUID> selectedPlaceIds;
}
