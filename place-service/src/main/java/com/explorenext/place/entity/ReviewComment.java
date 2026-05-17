package com.explorenext.place.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Entity
@Table(name = "review_comments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReviewComment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;
    @Column(nullable = false)
    private UUID userId;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;
}
