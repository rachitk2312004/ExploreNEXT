package com.explorenext.auth.dto.request;

import com.explorenext.auth.enums.SubscriptionType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class SubscriptionUpdateRequest {

    @NotNull
    private SubscriptionType type;

    private Instant expiryDate;
}
