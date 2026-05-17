package com.explorenext.social.document;

import com.explorenext.social.enums.PostStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Document(collection = "posts")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Post {
    @Id
    private String id;
    @Indexed
    private UUID userId;
    private String authorName;
    private String caption;
    @Builder.Default
    private List<String> hashtags = new ArrayList<>();
    @Builder.Default
    private List<MediaItem> media = new ArrayList<>();
    private UUID taggedPlaceId;
    private String taggedPlaceName;
    private String taggedPlaceSlug;
    @Builder.Default
    private long likeCount = 0;
    @Builder.Default
    private long commentCount = 0;
    @Builder.Default
    private long saveCount = 0;
    @Builder.Default
    private long shareCount = 0;
    @Builder.Default
    private double trendingScore = 0;
    @Builder.Default
    private PostStatus status = PostStatus.ACTIVE;
    @Indexed
    private Instant createdAt;
}
