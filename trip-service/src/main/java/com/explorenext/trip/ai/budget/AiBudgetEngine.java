package com.explorenext.trip.ai.budget;

import com.explorenext.trip.ai.planner.TravelIntent;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class AiBudgetEngine {

    public BudgetBreakdown build(TravelIntent intent) {
        BigDecimal total = intent.budget() != null ? intent.budget() : new BigDecimal("25000");
        BigDecimal accommodation = pct(total, 40);
        BigDecimal transport = pct(total, 25);
        BigDecimal activities = pct(total, 20);
        BigDecimal food = pct(total, 10);
        BigDecimal taxes = pct(total, 5);

        List<BudgetLineItem> items = List.of(
                new BudgetLineItem("Accommodation", accommodation, 40),
                new BudgetLineItem("Transport", transport, 25),
                new BudgetLineItem("Activities & sightseeing", activities, 20),
                new BudgetLineItem("Food & dining", food, 10),
                new BudgetLineItem("Taxes & fees", taxes, 5));

        return new BudgetBreakdown(total, items, accommodation, transport, activities, food, taxes);
    }

    private static BigDecimal pct(BigDecimal total, int percent) {
        return total.multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
