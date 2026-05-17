package com.explorenext.place.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ReviewResponse {
    private UUID id;
    private UUID userId;
    private int rating;
    private String title;
    private String content;
    private String status;
    private Instant createdAt;
}
