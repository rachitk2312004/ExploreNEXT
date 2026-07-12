package com.explorenext.booking.platform.service;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.refund.FinanceRefundBridge;
import com.explorenext.booking.finance.spi.RefundResult;
import com.explorenext.booking.platform.dto.RefundResponse;
import com.explorenext.booking.platform.entity.PlatformRefund;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.repository.PlatformRefundRepository;
import com.explorenext.booking.platform.spi.RefundSourceRegistry;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefundServiceTest {

    @Mock PlatformRefundRepository repository;
    @Mock RefundSourceRegistry sourceRegistry;
    @Mock NotificationService notificationService;
    @Mock FinanceRefundBridge financeRefundBridge;
    @Mock RefundAuthorization refundAuthorization;

    private RefundService service;
    private UUID bookingId;
    private UUID ownerId;
    private UUID strangerId;

    @BeforeEach
    void setUp() {
        service = new RefundService(
                repository, sourceRegistry, notificationService, financeRefundBridge, refundAuthorization);
        bookingId = UUID.randomUUID();
        ownerId = UUID.randomUUID();
        strangerId = UUID.randomUUID();
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void preview_delegatesAuthorization() {
        RefundSourceResolver.RefundQuote quote = quote(ownerId);
        when(sourceRegistry.quote(PlatformEntityType.HOTEL, bookingId)).thenReturn(quote);

        assertThat(service.preview(PlatformEntityType.HOTEL, bookingId, ownerId)).isEqualTo(quote);
        verify(refundAuthorization).assertCanAccessQuote(quote, ownerId);
    }

    @Test
    void preview_idorRejectedByAuthorization() {
        RefundSourceResolver.RefundQuote quote = quote(ownerId);
        when(sourceRegistry.quote(PlatformEntityType.HOTEL, bookingId)).thenReturn(quote);
        doThrow(new BookingException("Not authorized for this booking", HttpStatus.FORBIDDEN))
                .when(refundAuthorization).assertCanAccessQuote(quote, strangerId);

        assertThatThrownBy(() -> service.preview(PlatformEntityType.HOTEL, bookingId, strangerId))
                .isInstanceOf(BookingException.class)
                .extracting(ex -> ((BookingException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void request_blockedWhenCancellationRefundInManualReview() {
        authenticate(ownerId, "USER");
        when(sourceRegistry.quote(PlatformEntityType.HOTEL, bookingId)).thenReturn(quote(ownerId));
        when(repository.existsByEntityTypeAndBookingIdAndStatusInAndDeletedFalse(eq(PlatformEntityType.HOTEL),
                eq(bookingId), anyList())).thenReturn(true);

        assertThatThrownBy(() -> service.request(PlatformEntityType.HOTEL, bookingId, ownerId, "want money"))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("already in progress");
        verify(repository, never()).save(any());
    }

    @Test
    void complete_blockedWhenSiblingFailedCancellationRefundExists() {
        authenticate(ownerId, "ADMIN");
        UUID approvedId = UUID.randomUUID();
        PlatformRefund approved = PlatformRefund.builder()
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(bookingId)
                .userId(ownerId)
                .paidAmount(new BigDecimal("500"))
                .requestedAmount(new BigDecimal("500"))
                .approvedAmount(new BigDecimal("500"))
                .currency("INR")
                .status(RefundStatus.APPROVED)
                .build();
        approved.setId(approvedId);

        when(repository.findByIdAndDeletedFalse(approvedId)).thenReturn(java.util.Optional.of(approved));
        when(repository.existsByEntityTypeAndBookingIdAndStatusInAndIdNotAndDeletedFalse(
                eq(PlatformEntityType.HOTEL), eq(bookingId), anyList(), eq(approvedId)))
                .thenReturn(true);

        assertThatThrownBy(() -> service.complete(approvedId, ownerId))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("already in progress");
        verify(financeRefundBridge, never()).disburse(any());
    }

    @Test
    void complete_disbursesWhenNoSiblingConflict() {
        authenticate(ownerId, "ADMIN");
        UUID approvedId = UUID.randomUUID();
        PlatformRefund approved = PlatformRefund.builder()
                .entityType(PlatformEntityType.HOTEL)
                .bookingId(bookingId)
                .userId(ownerId)
                .paidAmount(new BigDecimal("500"))
                .requestedAmount(new BigDecimal("500"))
                .approvedAmount(new BigDecimal("500"))
                .currency("INR")
                .status(RefundStatus.APPROVED)
                .build();
        approved.setId(approvedId);

        when(repository.findByIdAndDeletedFalse(approvedId)).thenReturn(java.util.Optional.of(approved));
        when(repository.existsByEntityTypeAndBookingIdAndStatusInAndIdNotAndDeletedFalse(
                eq(PlatformEntityType.HOTEL), eq(bookingId), anyList(), eq(approvedId)))
                .thenReturn(false);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(financeRefundBridge.disburse(any()))
                .thenReturn(new RefundResult("rfnd_1", "REFUNDED", new BigDecimal("500")));

        RefundResponse response = service.complete(approvedId, ownerId);

        assertThat(response.getStatus()).isEqualTo(RefundStatus.REFUNDED);
        verify(financeRefundBridge).disburse(any());
    }

    private RefundSourceResolver.RefundQuote quote(UUID userId) {
        return new RefundSourceResolver.RefundQuote(
                bookingId, userId, UUID.randomUUID(), "INR",
                new BigDecimal("1000"), new BigDecimal("800"), "policy");
    }

    private void authenticate(UUID userId, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new SecurityUtils.AuthUser(userId, List.of(role)),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }
}
