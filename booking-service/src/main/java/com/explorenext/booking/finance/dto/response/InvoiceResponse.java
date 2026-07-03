package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.InvoiceStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class InvoiceResponse {
    private UUID id;
    private String invoiceNumber;
    private UUID orderId;
    private UUID userId;
    private UUID partnerId;
    private String currency;
    private BigDecimal subtotal;
    private BigDecimal couponAmount;
    private BigDecimal platformFee;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private BigDecimal gstPercent;
    private InvoiceStatus status;
    private Instant issuedAt;
    private Instant createdAt;
}
