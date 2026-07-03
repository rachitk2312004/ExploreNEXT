package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.WalletTransactionType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class WalletTransactionResponse {
    private UUID id;
    private UUID walletId;
    private UUID partnerId;
    private UUID orderId;
    private UUID settlementId;
    private UUID payoutId;
    private WalletTransactionType type;
    private BigDecimal amount;
    private String currency;
    private BigDecimal balanceAfter;
    private String description;
    private Instant createdAt;
}
