package com.explorenext.social.dto.request;

import com.explorenext.social.enums.ShareType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SharePostRequest {
  @NotNull
  private ShareType shareType;
}
