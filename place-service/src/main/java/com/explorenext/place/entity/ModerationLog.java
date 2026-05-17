package com.explorenext.place.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Entity
@Table(name = "moderation_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ModerationLog extends BaseEntity {
    @Column(nullable = false)
    private String entityType;
    @Column(nullable = false)
    private UUID entityId;
    @Column(nullable = false)
    private String action;
    @Column(nullable = false)
    private UUID performedBy;
    private String reason;
    private String previousStatus;
    private String newStatus;
}
