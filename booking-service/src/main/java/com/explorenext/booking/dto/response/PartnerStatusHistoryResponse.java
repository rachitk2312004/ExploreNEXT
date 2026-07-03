package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PartnerStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class PartnerStatusHistoryResponse {
    private UUID id;
    private PartnerStatus fromStatus;
    private PartnerStatus toStatus;
    private String note;
    private String actorRole;
    private Instant createdAt;
}
