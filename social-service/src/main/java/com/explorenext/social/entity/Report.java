package com.explorenext.social.entity;

import com.explorenext.social.enums.ReportPriority;
import com.explorenext.social.enums.ReportStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Report extends BaseEntity {
    @Column(nullable = false)
    private UUID reporterId;
    @Column(nullable = false)
    private String entityType;
    @Column(nullable = false)
    private String entityId;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ReportPriority priority = ReportPriority.MEDIUM;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ReportStatus status = ReportStatus.OPEN;
}
