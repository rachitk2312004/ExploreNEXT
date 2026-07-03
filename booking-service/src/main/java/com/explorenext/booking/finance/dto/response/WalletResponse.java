package com.explorenext.booking.finance.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class WalletResponse {
    private UUID id;
    private UUID partnerId;
    private String currency;
    private BigDecimal pendingBalance;
    private BigDecimal availableBalance;
    private BigDecimal withdrawableBalance;
}
