package com.explorenext.trip.ai.entity;

import com.explorenext.trip.ai.enums.AiEntityType;
import com.explorenext.trip.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "ai_recommendation_impressions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = "session")
@ToString(exclude = "session")
public class AiRecommendationImpression extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private AiPlannerSession session;

    @Column(name = "partner_id")
    private UUID partnerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 30)
    private AiEntityType entityType;

    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @Column(precision = 6, scale = 4)
    private BigDecimal score;

    @Column(nullable = false)
    @Builder.Default
    private boolean booked = false;
}
