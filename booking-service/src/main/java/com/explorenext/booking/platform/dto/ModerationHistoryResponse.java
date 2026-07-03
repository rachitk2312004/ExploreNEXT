package com.explorenext.booking.platform.dto;

import com.explorenext.booking.platform.enums.ModerationAction;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModerationHistoryResponse {
    private UUID id;
    private PlatformEntityType entityType;
    private UUID entityId;
    private String previousStatus;
    private String newStatus;
    private ModerationAction action;
    private UUID performedBy;
    private String note;
    private Instant createdAt;
}
