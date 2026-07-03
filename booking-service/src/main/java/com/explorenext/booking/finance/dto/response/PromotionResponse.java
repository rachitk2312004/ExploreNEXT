package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.PromotionType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
public class PromotionResponse {
    private UUID id;
    private String code;
    private String name;
    private String description;
    private PromotionType promotionType;
    private BigDecimal percentOff;
    private BigDecimal flatOff;
    private BigDecimal maxDiscount;
    private BigDecimal minSubtotal;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private boolean featured;
    private boolean seasonal;
    private String vertical;
    private Integer usageLimit;
    private int usageCount;
    private boolean active;
    private Instant createdAt;
}
