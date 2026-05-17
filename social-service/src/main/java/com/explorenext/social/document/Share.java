package com.explorenext.social.document;

import com.explorenext.social.enums.ShareType;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "shares")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Share {
    @Id
    private String id;
    private UUID userId;
    private String postId;
    private ShareType shareType;
    private Instant createdAt;
}
