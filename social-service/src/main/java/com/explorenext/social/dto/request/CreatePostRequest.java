package com.explorenext.social.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class CreatePostRequest {
  @Size(max = 2000)
  private String caption;
  private List<String> hashtags;
  private UUID taggedPlaceId;
  private String taggedPlaceName;
  private String taggedPlaceSlug;
  @NotBlank
  private String authorName;
}
