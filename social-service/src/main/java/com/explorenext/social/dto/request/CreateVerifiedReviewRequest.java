package com.explorenext.social.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class CreateVerifiedReviewRequest {
  @NotNull
  private UUID placeId;
  @NotBlank
  private String placeName;
  @NotBlank
  private String placeSlug;
  private UUID bookingId;
  @Min(1) @Max(5)
  private int rating;
  @NotBlank @Size(max = 255)
  private String title;
  @NotBlank
  private String body;
  private List<String> mediaUrls;
  private String travelTips;
}
