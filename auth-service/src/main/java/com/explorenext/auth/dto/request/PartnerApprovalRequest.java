package com.explorenext.auth.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PartnerApprovalRequest {

    @NotNull
    private boolean approved;

    private String rejectionReason;
}
