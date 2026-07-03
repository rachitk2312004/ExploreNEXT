package com.explorenext.booking.finance.spi;

import java.math.BigDecimal;

public record RefundResult(String providerRefundId, String status, BigDecimal amount) {}
