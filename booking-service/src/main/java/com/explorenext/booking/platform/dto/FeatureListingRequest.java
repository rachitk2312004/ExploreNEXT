package com.explorenext.booking.platform.dto;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeatureListingRequest {
    @NotNull
    private PlatformEntityType entityType;
    @NotNull
    private UUID entityId;
    /** Optional expiry; null = featured indefinitely. */
    private Instant featuredUntil;
    private int priority;
}
