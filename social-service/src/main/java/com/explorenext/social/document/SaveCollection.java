package com.explorenext.social.document;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "save_collections")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveCollection {
    @Id
    private String id;
    @Indexed
    private UUID userId;
    private String name;
    private String description;
    private Instant createdAt;
}
