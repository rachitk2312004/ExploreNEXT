package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.MonthlyEarningPoint;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PartnerEarningsResponse;
import com.explorenext.booking.dto.response.TransactionHistoryItem;
import com.explorenext.booking.entity.Booking;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PartnerEarning;
import com.explorenext.booking.entity.Payout;
import com.explorenext.booking.enums.EarningStatus;
import com.explorenext.booking.enums.PayoutStatus;
import com.explorenext.booking.repository.PartnerEarningRepository;
import com.explorenext.booking.repository.PayoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerEarningsService {
    private static final BigDecimal PLATFORM_FEE_RATE = new BigDecimal("0.10");

    private final PartnerEarningRepository earningRepository;
    private final PayoutRepository payoutRepository;

    @Transactional
    public void recordEarning(Partner partner, Booking booking) {
        if (earningRepository.existsByBookingIdAndDeletedFalse(booking.getId())) {
            return;
        }
        BigDecimal gross = booking.getTotalAmount();
        BigDecimal fee = gross.multiply(PLATFORM_FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = gross.subtract(fee);
        PartnerEarning earning = PartnerEarning.builder()
                .partner(partner)
                .bookingId(booking.getId())
                .grossAmount(gross)
                .platformFee(fee)
                .netAmount(net)
                .currency(booking.getCurrency())
                .status(EarningStatus.PENDING)
                .description("Booking " + booking.getId().toString().substring(0, 8))
                .build();
        earningRepository.save(earning);
    }

    @Transactional(readOnly = true)
    public PartnerEarningsResponse getEarnings(Partner partner, int page, int limit) {
        UUID partnerId = partner.getId();
        int size = Math.min(Math.max(limit, 1), 100);

        BigDecimal total = earningRepository.sumNetByPartner(partnerId);
        BigDecimal pending = earningRepository.sumNetByPartnerAndStatus(partnerId, EarningStatus.PENDING);
        BigDecimal completed = payoutRepository.sumByPartnerAndStatus(partnerId, PayoutStatus.COMPLETED);

        Instant from = Instant.now().minus(365, ChronoUnit.DAYS);
        List<MonthlyEarningPoint> monthly = new ArrayList<>();
        for (Object[] row : earningRepository.monthlyBreakdown(partnerId, from)) {
            monthly.add(MonthlyEarningPoint.builder()
                    .month((String) row[0])
                    .amount((BigDecimal) row[1])
                    .build());
        }

        var earningPage = earningRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(
                partnerId, PageRequest.of(page, size));
        List<TransactionHistoryItem> transactions = new ArrayList<>();
        for (PartnerEarning e : earningPage.getContent()) {
            transactions.add(TransactionHistoryItem.builder()
                    .id(e.getId())
                    .type("EARNING")
                    .amount(e.getNetAmount())
                    .currency(e.getCurrency())
                    .status(e.getStatus().name())
                    .description(e.getDescription())
                    .createdAt(e.getCreatedAt())
                    .build());
        }
        var payoutPage = payoutRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(
                partnerId, PageRequest.of(0, size));
        for (Payout p : payoutPage.getContent()) {
            transactions.add(TransactionHistoryItem.builder()
                    .id(p.getId())
                    .type("PAYOUT")
                    .amount(p.getAmount())
                    .currency(p.getCurrency())
                    .status(p.getStatus().name())
                    .description("Payout " + (p.getReference() != null ? p.getReference() : p.getId().toString().substring(0, 8)))
                    .createdAt(p.getCreatedAt())
                    .build());
        }
        transactions.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));

        return PartnerEarningsResponse.builder()
                .totalEarnings(total != null ? total : BigDecimal.ZERO)
                .pendingPayouts(pending != null ? pending : BigDecimal.ZERO)
                .completedPayouts(completed != null ? completed : BigDecimal.ZERO)
                .monthlyBreakdown(monthly)
                .transactions(PageResponse.<TransactionHistoryItem>builder()
                        .content(transactions.stream().limit(size).toList())
                        .page(page)
                        .size(size)
                        .totalElements(earningPage.getTotalElements() + payoutPage.getTotalElements())
                        .totalPages(Math.max(earningPage.getTotalPages(), payoutPage.getTotalPages()))
                        .last(earningPage.isLast())
                        .build())
                .build();
    }
}
