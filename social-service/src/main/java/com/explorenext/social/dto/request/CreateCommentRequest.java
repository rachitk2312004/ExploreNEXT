package com.explorenext.social.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateCommentRequest {
  @NotBlank @Size(max = 1000)
  private String content;
  @NotBlank
  private String authorName;
}
