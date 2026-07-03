package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.CouponScope;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
public class CouponResponse {
    private UUID id;
    private String code;
    private String description;
    private BigDecimal percentOff;
    private BigDecimal flatOff;
    private BigDecimal maxDiscount;
    private BigDecimal minSubtotal;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private boolean active;
    private UUID partnerId;
    private CouponScope scope;
    private Integer usageLimit;
    private int usageCount;
    private String vertical;
    private Instant createdAt;
}
