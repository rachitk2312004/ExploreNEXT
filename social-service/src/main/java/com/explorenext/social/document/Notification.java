package com.explorenext.social.document;

import com.explorenext.social.enums.NotificationType;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "notifications")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {
    @Id
    private String id;
    @Indexed
    private UUID userId;
    private NotificationType type;
    private String title;
    private String body;
    private String referenceId;
    @Builder.Default
    private boolean read = false;
    private Instant createdAt;
}
