package com.explorenext.booking.finance.dto.request;

import com.explorenext.booking.finance.enums.PromotionType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class PromotionUpsertRequest {
    private String code;
    private String name;
    private String description;
    private PromotionType promotionType = PromotionType.DISCOUNT;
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
    private boolean active = true;
}
