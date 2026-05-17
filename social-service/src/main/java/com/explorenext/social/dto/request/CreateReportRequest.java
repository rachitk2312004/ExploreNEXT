package com.explorenext.social.dto.request;

import com.explorenext.social.enums.ReportPriority;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateReportRequest {
  @NotBlank
  private String entityType;
  @NotBlank
  private String entityId;
  @NotBlank
  private String reason;
  private ReportPriority priority;
}
