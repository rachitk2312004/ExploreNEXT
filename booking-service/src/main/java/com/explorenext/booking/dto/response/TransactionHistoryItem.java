package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class TransactionHistoryItem {
    private UUID id;
    private String type;
    private BigDecimal amount;
    private String currency;
    private String status;
    private String description;
    private Instant createdAt;
}
