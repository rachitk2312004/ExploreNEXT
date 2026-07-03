package com.explorenext.trip.ai.dto.response;

import com.explorenext.trip.ai.enums.AiEntityType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class ImpressionResponse {
    private UUID id;
    private UUID sessionId;
    private UUID partnerId;
    private AiEntityType entityType;
    private UUID entityId;
    private BigDecimal score;
    private boolean booked;
    private Instant createdAt;
}
