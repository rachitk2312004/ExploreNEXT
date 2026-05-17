package com.explorenext.social.document;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "comments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Comment {
    @Id
    private String id;
    @Indexed
    private String postId;
    private UUID userId;
    private String authorName;
    private String content;
    private String parentId;
    @Builder.Default
    private long likeCount = 0;
    private Instant createdAt;
}
