package com.explorenext.booking.transport.rental;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/** Security deposit configuration and computed amount. */
@Data
@Builder
public class Deposit {
    private BigDecimal flatAmount;
    private BigDecimal percentOfFare;
    private BigDecimal computedAmount;
    private boolean refundable;
}
