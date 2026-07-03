package com.explorenext.booking.platform.dto;

import com.explorenext.booking.platform.enums.DocumentCategory;
import com.explorenext.booking.platform.enums.DocumentVerificationStatus;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponse {
    private UUID id;
    private PlatformEntityType entityType;
    private UUID entityId;
    private DocumentCategory category;
    private String fileUrl;
    private String fileName;
    private DocumentVerificationStatus status;
    private String adminNote;
    private UUID uploadedBy;
    private UUID reviewedBy;
    private Instant reviewedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
