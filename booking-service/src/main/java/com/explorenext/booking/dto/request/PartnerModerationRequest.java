package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PartnerModerationRequest {
    private String rejectionReason;
}
