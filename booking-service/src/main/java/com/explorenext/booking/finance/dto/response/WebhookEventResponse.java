package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.PaymentProviderType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class WebhookEventResponse {
    private UUID id;
    private PaymentProviderType provider;
    private String eventId;
    private String eventType;
    private boolean verified;
    private boolean processed;
    private Instant processedAt;
    private int retryCount;
    private String errorMessage;
    private Instant createdAt;
}
