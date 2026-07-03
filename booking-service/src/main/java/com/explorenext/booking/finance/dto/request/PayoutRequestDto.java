package com.explorenext.booking.finance.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PayoutRequestDto {
    @NotNull
    @Positive
    private BigDecimal amount;
}
