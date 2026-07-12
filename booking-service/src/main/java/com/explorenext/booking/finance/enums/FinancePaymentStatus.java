package com.explorenext.booking.finance.enums;

/** Lifecycle status for a row in {@code finance_payments}. */
public enum FinancePaymentStatus {
    PENDING,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    CANCELLED,
    REFUNDED,
    PARTIALLY_REFUNDED
}
