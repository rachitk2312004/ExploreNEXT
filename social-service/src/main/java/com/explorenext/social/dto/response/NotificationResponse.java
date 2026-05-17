package com.explorenext.social.dto.response;

import com.explorenext.social.enums.NotificationType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class NotificationResponse {
  private String id;
  private UUID userId;
  private NotificationType type;
  private String title;
  private String body;
  private String referenceId;
  private boolean read;
  private Instant createdAt;
}
