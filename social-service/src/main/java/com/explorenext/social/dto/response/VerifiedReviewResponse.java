package com.explorenext.social.dto.response;

import com.explorenext.social.enums.ReviewStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class VerifiedReviewResponse {
  private UUID id;
  private UUID userId;
  private UUID placeId;
  private String placeName;
  private String placeSlug;
  private UUID bookingId;
  private int rating;
  private String title;
  private String body;
  private List<String> mediaUrls;
  private String travelTips;
  private ReviewStatus status;
  private boolean verifiedTraveler;
  private Instant createdAt;
}
