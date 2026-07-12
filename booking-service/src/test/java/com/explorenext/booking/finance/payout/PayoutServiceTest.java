package com.explorenext.booking.finance.payout;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.request.PayoutRequestDto;
import com.explorenext.booking.finance.entity.FinancePayoutRequest;
import com.explorenext.booking.finance.enums.PayoutRequestStatus;
import com.explorenext.booking.finance.payout.spi.MockBankPayoutProvider;
import com.explorenext.booking.finance.payout.spi.PayoutProvider;
import com.explorenext.booking.finance.payout.spi.PayoutProviderRegistry;
import com.explorenext.booking.finance.payout.spi.RazorpayXPayoutProvider;
import com.explorenext.booking.finance.repository.FinancePayoutRequestRepository;
import com.explorenext.booking.finance.wallet.WalletService;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PayoutServiceTest {

    @Mock FinancePayoutRequestRepository payoutRepository;
    @Mock WalletService walletService;
    @Mock NotificationService notificationService;
    @Mock PartnerRepository partnerRepository;
    @Mock Environment environment;

    private AppProperties appProperties;
    private PayoutService payoutService;
    private MockBankPayoutProvider mockBank;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getPayment().getPayout().setProvider("MOCK");
        mockBank = new MockBankPayoutProvider();
        lenient().when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        PayoutProviderRegistry registry = new PayoutProviderRegistry(
                List.of(mockBank, new RazorpayXPayoutProvider(appProperties)),
                appProperties,
                environment);
        payoutService = new PayoutService(
                payoutRepository, walletService, notificationService, registry, partnerRepository);
    }

    @Test
    void processPayout_mockPaid_onlyWhenProviderConfirms() {
        UUID id = UUID.randomUUID();
        FinancePayoutRequest payout = approvedPayout(id);
        when(payoutRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(payout));
        when(payoutRepository.claimApprovedForProcessing(eq(id), any(), eq("MOCK_BANK"))).thenReturn(1);
        when(payoutRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = payoutService.processPayout(id);

        assertThat(response.getStatus()).isEqualTo(PayoutRequestStatus.PAID);
        assertThat(response.getBankReference()).startsWith("MOCK-BANK-");
        verify(walletService).debitForPayout(eq(payout.getPartnerId()), eq(payout.getAmount()), eq(id));
        verify(walletService, never()).creditBackFailedPayout(any(), any(), any());
    }

    @Test
    void processPayout_providerProcessing_doesNotMarkPaid() {
        UUID id = UUID.randomUUID();
        FinancePayoutRequest payout = approvedPayout(id);
        when(payoutRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(payout));
        when(payoutRepository.claimApprovedForProcessing(eq(id), any(), eq("MOCK_BANK"))).thenReturn(1);
        when(payoutRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PayoutProvider sticky = new PayoutProvider() {
            @Override public String providerId() { return "MOCK_BANK"; }
            @Override public PayoutResult initiatePayout(PayoutRequest request) {
                return new PayoutResult("prov-1", null, "PROCESSING");
            }
        };
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        appProperties.getPayment().getPayout().setProvider("MOCK");
        PayoutProviderRegistry registry = new PayoutProviderRegistry(List.of(sticky), appProperties, environment);
        payoutService = new PayoutService(
                payoutRepository, walletService, notificationService, registry, partnerRepository);

        var response = payoutService.processPayout(id);

        assertThat(response.getStatus()).isEqualTo(PayoutRequestStatus.PROCESSING);
        verify(walletService, never()).creditBackFailedPayout(any(), any(), any());
    }

    @Test
    void processPayout_providerFailed_creditsWalletAndMarksFailed() {
        UUID id = UUID.randomUUID();
        FinancePayoutRequest payout = approvedPayout(id);
        when(payoutRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(payout));
        when(payoutRepository.claimApprovedForProcessing(eq(id), any(), eq("MOCK_BANK"))).thenReturn(1);
        when(payoutRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PayoutProvider failing = new PayoutProvider() {
            @Override public String providerId() { return "MOCK_BANK"; }
            @Override public PayoutResult initiatePayout(PayoutRequest request) {
                return new PayoutResult(null, null, "FAILED");
            }
        };
        PayoutProviderRegistry registry = new PayoutProviderRegistry(List.of(failing), appProperties, environment);
        payoutService = new PayoutService(
                payoutRepository, walletService, notificationService, registry, partnerRepository);

        var response = payoutService.processPayout(id);

        assertThat(response.getStatus()).isEqualTo(PayoutRequestStatus.FAILED);
        verify(walletService).creditBackFailedPayout(eq(payout.getPartnerId()), eq(payout.getAmount()), eq(id));
    }

    @Test
    void processPayout_disabledProvider_throwsUnavailableWithoutDebit() {
        appProperties.getPayment().getPayout().setProvider("DISABLED");
        PayoutProviderRegistry registry = new PayoutProviderRegistry(
                List.of(mockBank), appProperties, environment);
        payoutService = new PayoutService(
                payoutRepository, walletService, notificationService, registry, partnerRepository);

        UUID id = UUID.randomUUID();
        when(payoutRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(approvedPayout(id)));

        assertThatThrownBy(() -> payoutService.processPayout(id))
                .isInstanceOf(BookingException.class)
                .satisfies(ex -> {
                    BookingException be = (BookingException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("PAYOUT_PROVIDER_UNAVAILABLE");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                });
        verify(walletService, never()).debitForPayout(any(), any(), any());
        verify(payoutRepository, never()).claimApprovedForProcessing(any(), any(), any());
    }

    @Test
    void processPayout_idempotentWhenAlreadyPaid() {
        UUID id = UUID.randomUUID();
        FinancePayoutRequest payout = approvedPayout(id);
        payout.setStatus(PayoutRequestStatus.PAID);
        payout.setBankReference("EXISTING");
        when(payoutRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(payout));

        var response = payoutService.processPayout(id);

        assertThat(response.getStatus()).isEqualTo(PayoutRequestStatus.PAID);
        verify(walletService, never()).debitForPayout(any(), any(), any());
        verify(payoutRepository, never()).claimApprovedForProcessing(any(), any(), any());
    }

    @Test
    void processPayout_processingWithProviderId_doesNotReinitiate() {
        UUID id = UUID.randomUUID();
        FinancePayoutRequest payout = approvedPayout(id);
        payout.setStatus(PayoutRequestStatus.PROCESSING);
        payout.setProviderPayoutId("rzx_123");
        when(payoutRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(payout));

        var response = payoutService.processPayout(id);

        assertThat(response.getStatus()).isEqualTo(PayoutRequestStatus.PROCESSING);
        verify(walletService, never()).debitForPayout(any(), any(), any());
    }

    @Test
    void requestPayout_whenDisabled_throwsUnavailable() {
        appProperties.getPayment().getPayout().setProvider("DISABLED");
        PayoutProviderRegistry registry = new PayoutProviderRegistry(List.of(mockBank), appProperties, environment);
        payoutService = new PayoutService(
                payoutRepository, walletService, notificationService, registry, partnerRepository);

        PayoutRequestDto dto = new PayoutRequestDto();
        dto.setAmount(new BigDecimal("100.00"));

        assertThatThrownBy(() -> payoutService.requestPayout(UUID.randomUUID(), dto))
                .isInstanceOf(BookingException.class)
                .satisfies(ex -> assertThat(((BookingException) ex).getErrorCode())
                        .isEqualTo("PAYOUT_PROVIDER_UNAVAILABLE"));
    }

    @Test
    void razorpayX_neverReturnsPaid() {
        RazorpayXPayoutProvider razorpayX = new RazorpayXPayoutProvider(appProperties);
        assertThat(razorpayX.isAvailable()).isFalse();
        assertThatThrownBy(() -> razorpayX.initiatePayout(new PayoutProvider.PayoutRequest(
                UUID.randomUUID(), UUID.randomUUID(), BigDecimal.TEN, "INR", null, "payout-1")))
                .isInstanceOf(BookingException.class)
                .satisfies(ex -> assertThat(((BookingException) ex).getErrorCode())
                        .isEqualTo("PAYOUT_PROVIDER_UNAVAILABLE"));
    }

    private static FinancePayoutRequest approvedPayout(UUID id) {
        FinancePayoutRequest payout = FinancePayoutRequest.builder()
                .partnerId(UUID.randomUUID())
                .walletId(UUID.randomUUID())
                .amount(new BigDecimal("250.00"))
                .currency("INR")
                .status(PayoutRequestStatus.APPROVED)
                .build();
        payout.setId(id);
        return payout;
    }
}
