package com.explorenext.trip.ai.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreatePlannerSessionRequest {
    @NotBlank
    private String prompt;
}
