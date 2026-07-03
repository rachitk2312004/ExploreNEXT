package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.finance.enums.InvoiceStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "finance_invoices", indexes = {
        @Index(name = "idx_finance_invoices_order", columnList = "order_id"),
        @Index(name = "idx_finance_invoices_user", columnList = "user_id,issued_at")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_finance_invoices_invoice_number", columnNames = "invoice_number")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinanceInvoice extends BaseEntity {
    @Column(name = "invoice_number", nullable = false, length = 32, unique = true)
    private String invoiceNumber;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "coupon_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal couponAmount = BigDecimal.ZERO;

    @Column(name = "platform_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal platformFee = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "gst_number", length = 64)
    private String gstNumber;

    @Column(name = "gst_percent", nullable = false, precision = 6, scale = 2)
    private BigDecimal gstPercent = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status = InvoiceStatus.ISSUED;

    @Column(name = "pdf_content", columnDefinition = "TEXT")
    private String pdfContent;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;
}
