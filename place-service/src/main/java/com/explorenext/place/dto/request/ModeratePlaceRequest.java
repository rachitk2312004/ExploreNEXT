package com.explorenext.place.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ModeratePlaceRequest {
    @NotNull private boolean approved;
    private String rejectionReason;
    private boolean verify;
}
