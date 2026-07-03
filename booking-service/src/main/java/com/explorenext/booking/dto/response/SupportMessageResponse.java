package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class SupportMessageResponse {
    private UUID id;
    private UUID senderId;
    private String content;
    private Instant createdAt;
}
