package com.explorenext.trip.ai.entity;

import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.ai.enums.AiSessionStatus;
import com.explorenext.trip.entity.BaseEntity;
import com.explorenext.trip.entity.Trip;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "ai_planner_sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = {"messages", "impressions", "trip"})
@ToString(exclude = {"messages", "impressions", "trip", "rawPrompt", "parsedIntentJson", "exportHtml"})
public class AiPlannerSession extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id")
    private Trip trip;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AiProviderType provider = AiProviderType.MOCK;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AiSessionStatus status = AiSessionStatus.ACTIVE;

    @Column(name = "raw_prompt", columnDefinition = "TEXT")
    private String rawPrompt;

    @Column(name = "parsed_intent_json", columnDefinition = "TEXT")
    private String parsedIntentJson;

    @Column(name = "share_token", unique = true, length = 64)
    private String shareToken;

    @Column(name = "export_html", columnDefinition = "TEXT")
    private String exportHtml;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<AiPlannerMessage> messages = new HashSet<>();

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<AiRecommendationImpression> impressions = new HashSet<>();
}
