package com.explorenext.booking.transport.rental;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/** Damage assessment at return; feeds damage fee calculation. */
@Data
@Builder
public class DamageAssessment {
    private String description;
    private BigDecimal estimatedCost;
    private boolean majorDamage;
}
