package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PartnerStatus;
import com.explorenext.booking.enums.PartnerType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class PartnerResponse {
    private UUID id;
    private UUID userId;
    private String businessName;
    private PartnerType partnerType;
    private PartnerStatus status;
    private String contactEmail;
    private String contactPhone;
    private String city;
    private String state;
    private String country;
    private String rejectionReason;
    private Instant approvedAt;
    private Instant createdAt;
}
