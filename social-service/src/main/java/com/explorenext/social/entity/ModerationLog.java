package com.explorenext.social.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "moderation_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ModerationLog extends BaseEntity {
    @Column(nullable = false)
    private UUID moderatorId;
    @Column(nullable = false)
    private String entityType;
    @Column(nullable = false)
    private String entityId;
    @Column(nullable = false)
    private String action;
    private String reason;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> metadata;
}
