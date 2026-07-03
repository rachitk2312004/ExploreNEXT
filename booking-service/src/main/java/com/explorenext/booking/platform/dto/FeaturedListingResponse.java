package com.explorenext.booking.platform.dto;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeaturedListingResponse {
    private UUID id;
    private PlatformEntityType entityType;
    private UUID entityId;
    private boolean featured;
    private boolean active;
    private Instant featuredUntil;
    private int priority;
    private Instant createdAt;
    private Instant updatedAt;
}
