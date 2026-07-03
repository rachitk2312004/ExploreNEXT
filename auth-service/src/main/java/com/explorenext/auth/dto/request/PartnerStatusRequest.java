package com.explorenext.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request body for the internal partner-status endpoint.
 * Carries the new booking-service partner status to sync onto the user row
 * so the next JWT reflects the updated state without a cross-service call.
 */
@Data
public class PartnerStatusRequest {

    /** One of PENDING, APPROVED, REJECTED, SUSPENDED — mirrors booking-service PartnerStatus. */
    @NotBlank
    private String status;
}
