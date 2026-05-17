package com.explorenext.social.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "admin_actions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAction extends BaseEntity {
    @Column(nullable = false)
    private UUID adminId;
    @Column(nullable = false)
    private String actionType;
    @Column(nullable = false)
    private String targetType;
    @Column(nullable = false)
    private String targetId;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> details;
}
