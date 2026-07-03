package com.explorenext.trip.ai.budget;

import java.math.BigDecimal;
import java.util.List;

public record BudgetBreakdown(
        BigDecimal totalBudget,
        List<BudgetLineItem> items,
        BigDecimal accommodation,
        BigDecimal transport,
        BigDecimal activities,
        BigDecimal food,
        BigDecimal taxesAndFees
) {}
