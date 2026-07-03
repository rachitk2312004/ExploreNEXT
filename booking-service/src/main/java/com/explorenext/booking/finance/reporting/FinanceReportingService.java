package com.explorenext.booking.finance.reporting;

import com.explorenext.booking.finance.dto.response.FinanceDashboardResponse;
import com.explorenext.booking.finance.dto.response.PartnerFinanceDashboardResponse;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.ReportingPeriod;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import com.explorenext.booking.finance.repository.FinanceSettlementRepository;
import com.explorenext.booking.finance.wallet.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FinanceReportingService {
    private final FinancePaymentRepository paymentRepository;
    private final FinanceOrderRepository orderRepository;
    private final FinanceSettlementRepository settlementRepository;
    private final WalletService walletService;

    @Transactional(readOnly = true)
    public FinanceDashboardResponse adminDashboard(ReportingPeriod period) {
        Instant[] range = periodRange(period);
        Instant from = range[0];
        Instant to = range[1];

        BigDecimal revenue = paymentRepository.sumCapturedAmountBetween(from, to);
        BigDecimal commission = orderRepository.sumPlatformFeeBetween(from, to);
        BigDecimal settlements = settlementRepository.sumPaidEarningsBetween(from, to);
        BigDecimal refunds = paymentRepository.sumRefundedAmountBetween(from, to);
        BigDecimal taxes = orderRepository.sumTaxAmountBetween(from, to);
        long paymentCount = paymentRepository.countByDeletedFalseAndStatusAndCapturedAtGreaterThanEqualAndCapturedAtLessThan(
                FinancePaymentStatus.CAPTURED, from, to);

        return FinanceDashboardResponse.builder()
                .period(period)
                .from(from)
                .to(to)
                .revenue(revenue)
                .commission(commission)
                .settlements(settlements)
                .refunds(refunds)
                .taxes(taxes)
                .partnerEarnings(settlements)
                .orderCount(paymentCount)
                .paymentCount(paymentCount)
                .build();
    }

    @Transactional(readOnly = true)
    public FinanceDashboardResponse guestDashboard(UUID userId) {
        Instant to = Instant.now();
        Instant from = to.minus(365, ChronoUnit.DAYS);
        BigDecimal spent = paymentRepository.sumCapturedAmountForUserBetween(userId, from, to);
        long paymentCount = paymentRepository.countByUserIdAndDeletedFalseAndStatusAndCapturedAtGreaterThanEqualAndCapturedAtLessThan(
                userId, FinancePaymentStatus.CAPTURED, from, to);
        return FinanceDashboardResponse.builder()
                .period(ReportingPeriod.YEARLY)
                .from(from)
                .to(to)
                .revenue(spent)
                .paymentCount(paymentCount)
                .orderCount(paymentCount)
                .build();
    }

    @Transactional(readOnly = true)
    public PartnerFinanceDashboardResponse partnerReport(UUID partnerId, ReportingPeriod period) {
        Instant[] range = periodRange(period);
        Instant from = range[0];
        Instant to = range[1];

        BigDecimal gross = settlementRepository.sumGrossForPartnerBetween(partnerId, from, to);
        BigDecimal fees = settlementRepository.sumPlatformFeeForPartnerBetween(partnerId, from, to);
        BigDecimal paid = settlementRepository.sumPaidEarningsForPartnerBetween(partnerId, from, to);
        BigDecimal pending = settlementRepository.sumPendingEarningsForPartner(partnerId);
        var wallet = walletService.getBalance(partnerId);
        long bookings = orderRepository.countByPartnerIdAndDeletedFalseAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                partnerId, from, to);

        return PartnerFinanceDashboardResponse.builder()
                .partnerId(partnerId)
                .period(period)
                .from(from)
                .to(to)
                .grossEarnings(gross)
                .platformFees(fees)
                .settlementsPaid(paid)
                .pendingSettlements(pending)
                .withdrawableBalance(wallet.getWithdrawableBalance())
                .bookingCount(bookings)
                .build();
    }

    private static Instant[] periodRange(ReportingPeriod period) {
        Instant to = Instant.now();
        Instant from = switch (period) {
            case DAILY -> to.minus(1, ChronoUnit.DAYS);
            case WEEKLY -> to.minus(7, ChronoUnit.DAYS);
            case MONTHLY -> LocalDate.now(ZoneOffset.UTC).minusMonths(1).atStartOfDay().toInstant(ZoneOffset.UTC);
            case YEARLY -> LocalDate.now(ZoneOffset.UTC).minusYears(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        };
        return new Instant[]{from, to};
    }
}
