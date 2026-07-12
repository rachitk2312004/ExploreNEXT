package com.explorenext.booking.finance.invoice;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.response.InvoiceResponse;
import com.explorenext.booking.finance.entity.FinanceInvoice;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.enums.InvoiceStatus;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.repository.FinanceInvoiceRepository;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.service.NotificationService;
import com.explorenext.booking.enums.NotificationType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvoiceService {
    private final FinanceInvoiceRepository invoiceRepository;
    private final FinanceOrderRepository orderRepository;
    private final FinancePaymentRepository paymentRepository;
    private final NotificationService notificationService;

    @Transactional
    public InvoiceResponse generateForOrder(UUID orderId) {
        List<FinanceInvoice> existing = invoiceRepository.findByOrderIdAndDeletedFalse(orderId);
        if (!existing.isEmpty()) {
            return toResponse(existing.getFirst());
        }

        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new BookingException("Order not found", HttpStatus.NOT_FOUND));

        String invoiceNumber = nextInvoiceNumber();
        String paymentRef = paymentRepository.findByOrderIdAndDeletedFalse(orderId).stream()
                .filter(p -> p.getStatus() == FinancePaymentStatus.CAPTURED
                        || p.getStatus() == FinancePaymentStatus.PARTIALLY_REFUNDED
                        || p.getStatus() == FinancePaymentStatus.REFUNDED)
                .map(FinancePayment::getProviderPaymentId)
                .filter(id -> id != null && !id.isBlank())
                .findFirst()
                .orElse(order.getOrderNumber());
        String pdfContent = buildHtml(order, invoiceNumber, paymentRef);

        FinanceInvoice invoice = FinanceInvoice.builder()
                .invoiceNumber(invoiceNumber)
                .orderId(order.getId())
                .userId(order.getUserId())
                .partnerId(order.getPartnerId())
                .currency(order.getCurrency())
                .subtotal(order.getSubtotal())
                .couponAmount(order.getCouponAmount())
                .platformFee(order.getPlatformFee())
                .taxAmount(order.getTaxAmount())
                .totalAmount(order.getTotalAmount())
                .gstPercent(order.getGstPercent())
                .status(InvoiceStatus.ISSUED)
                .pdfContent(pdfContent)
                .issuedAt(Instant.now())
                .build();
        invoice = invoiceRepository.save(invoice);

        notificationService.notify(order.getUserId(), NotificationType.INVOICE_GENERATED,
                "Invoice generated", "Invoice " + invoiceNumber + " is ready for download.", order.getId());
        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(UUID id) {
        return toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceForUser(UUID id, UUID userId) {
        FinanceInvoice invoice = require(id);
        if (!invoice.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this invoice", HttpStatus.FORBIDDEN);
        }
        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public String downloadPdf(UUID id) {
        FinanceInvoice invoice = require(id);
        if (invoice.getPdfContent() == null) {
            throw new BookingException("Invoice PDF not available", HttpStatus.NOT_FOUND);
        }
        return invoice.getPdfContent();
    }

    @Transactional(readOnly = true)
    public String downloadPdfForUser(UUID id, UUID userId) {
        FinanceInvoice invoice = require(id);
        if (!invoice.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this invoice", HttpStatus.FORBIDDEN);
        }
        if (invoice.getPdfContent() == null) {
            throw new BookingException("Invoice PDF not available", HttpStatus.NOT_FOUND);
        }
        return invoice.getPdfContent();
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> listByUser(UUID userId, int page, int size) {
        return PageResponse.from(invoiceRepository
                .findByUserIdAndDeletedFalseOrderByIssuedAtDesc(userId, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> listByPartner(UUID partnerId, int page, int size) {
        return PageResponse.from(invoiceRepository
                .findByPartnerIdAndDeletedFalseOrderByIssuedAtDesc(partnerId, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    private FinanceInvoice require(UUID id) {
        return invoiceRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Invoice not found", HttpStatus.NOT_FOUND));
    }

    private String nextInvoiceNumber() {
        int year = Year.now().getValue();
        String prefix = "INV-" + year + "-";
        long seq = invoiceRepository.countByInvoiceNumberPrefix(prefix) + 1;
        return prefix + String.format("%06d", seq);
    }

    private static String buildHtml(FinanceOrder order, String invoiceNumber, String paymentRef) {
        return """
                <!DOCTYPE html>
                <html><head><title>Invoice %s</title></head><body>
                <h1>Tax Invoice</h1>
                <p>Invoice: %s</p>
                <p>Order: %s</p>
                <p>Payment reference: %s</p>
                <table border="1" cellpadding="6">
                <tr><td>Subtotal</td><td>%s %s</td></tr>
                <tr><td>Coupon discount</td><td>%s %s</td></tr>
                <tr><td>Platform fee</td><td>%s %s</td></tr>
                <tr><td>GST (%s%%)</td><td>%s %s</td></tr>
                <tr><td><strong>Total</strong></td><td><strong>%s %s</strong></td></tr>
                </table>
                </body></html>
                """.formatted(
                invoiceNumber, invoiceNumber, order.getOrderNumber(), paymentRef,
                order.getCurrency(), order.getSubtotal(),
                order.getCurrency(), order.getCouponAmount(),
                order.getCurrency(), order.getPlatformFee(),
                order.getGstPercent(), order.getCurrency(), order.getTaxAmount(),
                order.getCurrency(), order.getTotalAmount());
    }

    private InvoiceResponse toResponse(FinanceInvoice i) {
        return InvoiceResponse.builder()
                .id(i.getId())
                .invoiceNumber(i.getInvoiceNumber())
                .orderId(i.getOrderId())
                .userId(i.getUserId())
                .partnerId(i.getPartnerId())
                .currency(i.getCurrency())
                .subtotal(i.getSubtotal())
                .couponAmount(i.getCouponAmount())
                .platformFee(i.getPlatformFee())
                .taxAmount(i.getTaxAmount())
                .totalAmount(i.getTotalAmount())
                .gstPercent(i.getGstPercent())
                .status(i.getStatus())
                .issuedAt(i.getIssuedAt())
                .createdAt(i.getCreatedAt())
                .build();
    }
}
