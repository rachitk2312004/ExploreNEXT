package com.explorenext.social.dto.request;

import com.explorenext.social.enums.UserAccountStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class SuspendUserRequest {
  @NotNull
  private UserAccountStatus status;
  private String reason;
  private Instant suspendedUntil;
}
