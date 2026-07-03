package com.explorenext.booking.finance.tax;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class TaxEngine {
    public TaxResult calculateGst(BigDecimal taxableAmount, BigDecimal gstPercent) {
        return calculate(taxableAmount, gstPercent, "GST");
    }

    public TaxResult calculateVat(BigDecimal taxableAmount, BigDecimal vatPercent) {
        return calculate(taxableAmount, vatPercent, "VAT");
    }

    private TaxResult calculate(BigDecimal taxableAmount, BigDecimal percent, String taxType) {
        BigDecimal base = taxableAmount == null ? BigDecimal.ZERO : taxableAmount;
        BigDecimal rate = percent == null ? BigDecimal.ZERO : percent;
        BigDecimal taxAmount = base.multiply(rate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new TaxResult(taxAmount, rate, taxType);
    }

    public record TaxResult(BigDecimal taxAmount, BigDecimal percent, String taxType) {}
}
