package com.explorenext.auth.dto.request;

import lombok.Data;

import java.util.UUID;

/**
 * Request body for the internal user-activation endpoint.
 * bookingPartnerId is optional — only present when activation is triggered by
 * a booking-service partner approval (Phase 1+). Omitting it preserves
 * backward-compatible behaviour for callers that do not set the field.
 */
@Data
public class ActivateUserRequest {

    /**
     * UUID of the Partner row in booking-service.
     * Set on approval so the auth JWT can carry it without a cross-service call.
     */
    private UUID bookingPartnerId;
}
