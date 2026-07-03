package com.explorenext.booking.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyReviewResponse {
    private UUID id;
    private UUID userId;
    private String guestName;
    private int rating;
    private Integer cleanliness;
    private Integer location;
    private Integer staff;
    private Integer facilities;
    private Integer value;
    private String comment;
    private List<String> photos;
    private String partnerReply;
    private Instant partnerRepliedAt;
    /** Guests may edit/delete their review until this instant. */
    private Instant editableUntil;
    private Instant createdAt;
}
