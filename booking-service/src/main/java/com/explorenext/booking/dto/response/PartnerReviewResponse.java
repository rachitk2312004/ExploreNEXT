package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class PartnerReviewResponse {
    private UUID id;
    private UUID inventoryId;
    private String listingName;
    private UUID guestUserId;
    private String guestName;
    private String guestEmail;
    private int rating;
    private String title;
    private String comment;
    private String partnerReply;
    private Instant partnerRepliedAt;
    private Instant createdAt;
}
