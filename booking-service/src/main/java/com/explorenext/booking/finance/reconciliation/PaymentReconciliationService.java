package com.explorenext.booking.finance.reconciliation;

import com.explorenext.booking.finance.audit.FinanceAuditService;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.finance.repository.FinanceSettlementRepository;
import com.explorenext.booking.finance.spi.PaymentLookupResult;
import com.explorenext.booking.finance.spi.PaymentProvider;
import com.explorenext.booking.finance.spi.PaymentProviderRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Nightly reconciliation: compare provider state with finance DB and repair safe inconsistencies.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentReconciliationService {
    private final FinancePaymentRepository paymentRepository;
    private final FinanceSettlementRepository settlementRepository;
    private final PaymentProviderRegistry providerRegistry;
    private final PaymentService paymentService;
    private final FinanceAuditService auditService;

    public record ReconciliationReport(
            Instant ranAt,
            int scanned,
            int repaired,
            int mismatches,
            List<String> findings
    ) {}

    @Transactional
    public ReconciliationReport reconcileRecent() {
        Instant from = Instant.now().minus(2, ChronoUnit.DAYS);
        var page = paymentRepository.findByDeletedFalseOrderByCreatedAtDesc(PageRequest.of(0, 200));
        List<String> findings = new ArrayList<>();
        int scanned = 0;
        int repaired = 0;
        int mismatches = 0;

        for (FinancePayment payment : page) {
            if (payment.getCreatedAt() != null && payment.getCreatedAt().isBefore(from)) {
                continue;
            }
            if (payment.getProvider() != PaymentProviderType.RAZORPAY
                    || payment.getProviderPaymentId() == null) {
                continue;
            }
            scanned++;
            try {
                PaymentProvider gateway = providerRegistry.getByType(payment.getProvider());
                PaymentLookupResult lookup = gateway.lookupPayment(payment.getProviderPaymentId());
                if ("CAPTURED".equalsIgnoreCase(lookup.status())
                        && payment.getStatus() != FinancePaymentStatus.CAPTURED
                        && payment.getStatus() != FinancePaymentStatus.REFUNDED
                        && payment.getStatus() != FinancePaymentStatus.PARTIALLY_REFUNDED) {
                    paymentService.completeCapture(payment, payment.getProviderPaymentId(), payment.getPaymentMethod());
                    repaired++;
                    findings.add("Repaired capture for payment " + payment.getId());
                } else if ("FAILED".equalsIgnoreCase(lookup.status())
                        && payment.getStatus() == FinancePaymentStatus.PENDING) {
                    paymentService.markFailed(payment, "Reconciled as failed at provider");
                    repaired++;
                    findings.add("Repaired failure for payment " + payment.getId());
                } else if ("CAPTURED".equalsIgnoreCase(lookup.status())
                        && payment.getStatus() == FinancePaymentStatus.CAPTURED
                        && settlementRepository.findByOrderIdAndDeletedFalse(payment.getOrderId()).isEmpty()) {
                    // Settlement missing — completeCapture is idempotent for payment but will create settlement
                    paymentService.completeCapture(payment, payment.getProviderPaymentId(), payment.getPaymentMethod());
                    repaired++;
                    findings.add("Repaired missing settlement for payment " + payment.getId());
                } else if (lookup.amount() != null
                        && payment.getAmount().compareTo(lookup.amount()) != 0) {
                    mismatches++;
                    findings.add("Amount mismatch payment " + payment.getId()
                            + " db=" + payment.getAmount() + " provider=" + lookup.amount());
                }
            } catch (Exception ex) {
                mismatches++;
                findings.add("Lookup failed for payment " + payment.getId() + ": " + ex.getMessage());
            }
        }

        ReconciliationReport report = new ReconciliationReport(
                Instant.now(), scanned, repaired, mismatches, findings);
        auditService.log(null, "SYSTEM", "PAYMENT_RECONCILIATION", "ReconciliationReport",
                UUID.randomUUID(),
                Map.of("scanned", scanned, "repaired", repaired, "mismatches", mismatches,
                        "findings", findings.size()));
        log.info("Payment reconciliation: scanned={} repaired={} mismatches={}",
                scanned, repaired, mismatches);
        return report;
    }
}
