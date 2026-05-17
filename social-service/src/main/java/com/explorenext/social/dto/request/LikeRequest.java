package com.explorenext.social.dto.request;

import com.explorenext.social.enums.LikeTargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LikeRequest {
  @NotBlank
  private String targetId;
  @NotNull
  private LikeTargetType targetType;
  private String postId;
}
