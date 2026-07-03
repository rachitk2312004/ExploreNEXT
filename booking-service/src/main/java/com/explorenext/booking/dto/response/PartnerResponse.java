package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PartnerStatus;
import com.explorenext.booking.enums.PartnerType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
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
    private String addressLine1;
    private String city;
    private String state;
    private String country;
    private String postalCode;
    private String taxId;
    private String panNumber;
    private String description;
    private String website;
    private Double latitude;
    private Double longitude;
    private String mapsLink;
    private String rejectionReason;
    private Instant termsAcceptedAt;
    private Instant submittedAt;
    private Instant approvedAt;
    private Instant createdAt;
    /** True only once the application is APPROVED — partners cannot publish listings before then. */
    private boolean canPublish;
    /** Most recent admin note (rejection reason or requested-documents message). */
    private String latestNote;
    private List<PartnerStatusHistoryResponse> statusHistory;
}
