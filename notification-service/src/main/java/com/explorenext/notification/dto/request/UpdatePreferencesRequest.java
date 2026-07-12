package com.explorenext.notification.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdatePreferencesRequest {
    @NotNull
    private Boolean bookingUpdates;
    @NotNull
    private Boolean tripReminders;
    @NotNull
    private Boolean socialActivity;
    @NotNull
    private Boolean promotions;
    @NotNull
    private Boolean pushEnabled;
    @NotNull
    private Boolean emailProduct;
}
