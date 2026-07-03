package com.explorenext.trip.ai.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PlannerChatRequest {
    @NotBlank
    private String message;
}
