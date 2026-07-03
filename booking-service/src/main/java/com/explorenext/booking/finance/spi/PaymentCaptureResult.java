package com.explorenext.booking.finance.spi;

import java.math.BigDecimal;

public record PaymentCaptureResult(String status, BigDecimal capturedAmount) {}
