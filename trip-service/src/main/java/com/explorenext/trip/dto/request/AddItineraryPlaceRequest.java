package com.explorenext.trip.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class AddItineraryPlaceRequest {
    @NotNull
    private UUID externalPlaceId;
    @Min(1)
    private int dayNumber = 1;
}
