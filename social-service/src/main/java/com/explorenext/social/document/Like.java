package com.explorenext.social.document;

import com.explorenext.social.enums.LikeTargetType;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "likes")
@CompoundIndex(name = "user_target_unique", def = "{'userId': 1, 'targetType': 1, 'targetId': 1}", unique = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Like {
    @Id
    private String id;
    @Indexed
    private UUID userId;
    private String targetId;
    private LikeTargetType targetType;
    private String postId;
    private String commentId;
    private Instant createdAt;
}
