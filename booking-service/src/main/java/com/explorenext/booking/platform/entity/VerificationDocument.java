package com.explorenext.booking.platform.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.platform.enums.DocumentCategory;
import com.explorenext.booking.platform.enums.DocumentVerificationStatus;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * A verification document attached to any platform entity (hotel, taxi, …).
 * Reusable across verticals; stores the file, category and verification state.
 */
@Entity
@Table(name = "verification_documents", indexes = {
        @Index(name = "idx_verif_docs_entity", columnList = "entity_type,entity_id"),
        @Index(name = "idx_verif_docs_status", columnList = "status")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerificationDocument extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 16)
    private PlatformEntityType entityType;

    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DocumentCategory category;

    @Column(name = "file_url", nullable = false, columnDefinition = "TEXT")
    private String fileUrl;

    @Column(name = "public_id")
    private String publicId;

    private String fileName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private DocumentVerificationStatus status = DocumentVerificationStatus.PENDING;

    @Column(name = "admin_note", columnDefinition = "TEXT")
    private String adminNote;

    @Column(name = "uploaded_by")
    private UUID uploadedBy;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;
}
