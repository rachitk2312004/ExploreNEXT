package com.explorenext.trip.ai.budget;

import java.math.BigDecimal;

public record BudgetLineItem(String label, BigDecimal amount, int percent) {}
