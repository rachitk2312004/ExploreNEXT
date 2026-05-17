package com.explorenext.social.dto.response;

import com.explorenext.social.enums.ReportPriority;
import com.explorenext.social.enums.ReportStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class ReportResponse {
  private UUID id;
  private UUID reporterId;
  private String entityType;
  private String entityId;
  private String reason;
  private ReportPriority priority;
  private ReportStatus status;
  private Instant createdAt;
}
