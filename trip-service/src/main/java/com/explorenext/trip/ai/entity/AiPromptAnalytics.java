package com.explorenext.trip.ai.entity;

import com.explorenext.trip.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "ai_prompt_analytics")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class AiPromptAnalytics extends BaseEntity {
    @Column(length = 200)
    private String destination;

    @Column(name = "prompt_text", columnDefinition = "TEXT")
    private String promptText;

    @Column(nullable = false)
    @Builder.Default
    private boolean success = false;

    @Column(name = "user_id")
    private UUID userId;
}
