package com.explorenext.booking.finance.settlement;

import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.finance.audit.FinanceAuditService;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PaymentProviderType;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.finance.repository.FinanceSettlementRepository;
import com.explorenext.booking.finance.wallet.WalletService;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SettlementServiceNotifyTest {

    @Mock FinanceSettlementRepository settlementRepository;
    @Mock FinanceOrderRepository orderRepository;
    @Mock WalletService walletService;
    @Mock FinanceAuditService auditService;
    @Mock NotificationService notificationService;
    @Mock PartnerRepository partnerRepository;

    @InjectMocks SettlementService settlementService;

    @Test
    void scheduleFromPayment_notifiesPartnerNotGuest() {
        UUID guestId = UUID.randomUUID();
        UUID partnerId = UUID.randomUUID();
        UUID partnerUserId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        FinancePayment payment = FinancePayment.builder()
                .orderId(orderId)
                .userId(guestId)
                .amount(new BigDecimal("1000"))
                .currency("INR")
                .provider(PaymentProviderType.MOCK)
                .status(FinancePaymentStatus.CAPTURED)
                .refundedAmount(BigDecimal.ZERO)
                .build();
        payment.setId(UUID.randomUUID());

        FinanceOrder order = FinanceOrder.builder()
                .orderNumber("ORD-1")
                .userId(guestId)
                .partnerId(partnerId)
                .bookingId(bookingId)
                .entityType(PlatformEntityType.HOTEL)
                .currency("INR")
                .subtotal(new BigDecimal("1000"))
                .platformFee(new BigDecimal("100"))
                .taxAmount(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("1000"))
                .build();
        order.setId(orderId);

        Partner partner = Partner.builder()
                .userId(partnerUserId)
                .businessName("Test Partner")
                .partnerType(com.explorenext.booking.enums.PartnerType.HOTEL_OWNER)
                .status(com.explorenext.booking.enums.PartnerStatus.APPROVED)
                .build();
        partner.setId(partnerId);

        when(settlementRepository.findByOrderIdAndDeletedFalse(orderId)).thenReturn(List.of());
        when(orderRepository.findByIdAndDeletedFalse(orderId)).thenReturn(Optional.of(order));
        when(settlementRepository.save(any())).thenAnswer(inv -> {
            var s = inv.getArgument(0);
            ((com.explorenext.booking.finance.entity.FinanceSettlement) s).setId(UUID.randomUUID());
            return s;
        });
        when(partnerRepository.findById(partnerId)).thenReturn(Optional.of(partner));

        settlementService.scheduleFromPayment(payment);

        verify(notificationService).notifyPartner(
                eq(partnerUserId),
                eq(NotificationType.SETTLEMENT_COMPLETED),
                anyString(),
                anyString(),
                eq(bookingId));
        verify(notificationService, never()).notify(eq(guestId), any(), any(), any(), any());
    }
}
