package com.explorenext.booking.finance.dto.request;

import com.explorenext.booking.finance.enums.CouponScope;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class CouponUpsertRequest {
    private String code;
    private String description;
    private BigDecimal percentOff;
    private BigDecimal flatOff;
    private BigDecimal maxDiscount;
    private BigDecimal minSubtotal;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private boolean active = true;
    private UUID partnerId;
    private CouponScope scope = CouponScope.PLATFORM;
    private Integer usageLimit;
    private String vertical;
}
