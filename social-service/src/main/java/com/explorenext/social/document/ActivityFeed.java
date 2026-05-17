package com.explorenext.social.document;

import com.explorenext.social.enums.ActivityType;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Document(collection = "activity_feeds")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivityFeed {
    @Id
    private String id;
    @Indexed
    private UUID userId;
    private ActivityType activityType;
    private String referenceId;
    private Map<String, Object> metadata;
    private Instant createdAt;
}
