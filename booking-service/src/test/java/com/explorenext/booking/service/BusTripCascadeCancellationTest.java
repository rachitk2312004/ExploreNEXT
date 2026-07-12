package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.BusTripCancellationResponse;
import com.explorenext.booking.entity.BusBooking;
import com.explorenext.booking.entity.BusOperator;
import com.explorenext.booking.entity.BusTrip;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.BusBookingStatus;
import com.explorenext.booking.enums.BusTripStatus;
import com.explorenext.booking.platform.dto.CancellationResult;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundPolicyType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.service.CancellationRefundService;
import com.explorenext.booking.repository.BusBookingRepository;
import com.explorenext.booking.repository.BusBookingSeatRepository;
import com.explorenext.booking.repository.BusTripRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusTripCascadeCancellationTest {

    @Mock BusTripRepository tripRepository;
    @Mock BusBookingSeatRepository seatRepo;
    @Mock BusBookingRepository bookingRepository;
    @Mock BusOperatorService operatorService;
    @Mock BusFleetService fleetService;
    @Mock BusRouteService routeService;
    @Mock BusMapper mapper;
    @Mock BusSeatLayoutHelper seatLayoutHelper;
    @Mock ObjectProvider<CancellationRefundService> cancellationRefundService;
    @Mock CancellationRefundService refundService;

    private BusTripService tripService;
    private Partner partner;
    private UUID operatorId;
    private UUID tripId;

    @BeforeEach
    void setUp() {
        tripService = new BusTripService(
                tripRepository, seatRepo, bookingRepository, operatorService, fleetService,
                routeService, mapper, seatLayoutHelper, new ObjectMapper(), cancellationRefundService);
        partner = Partner.builder().userId(UUID.randomUUID()).build();
        partner.setId(UUID.randomUUID());
        operatorId = UUID.randomUUID();
        tripId = UUID.randomUUID();
        when(cancellationRefundService.getObject()).thenReturn(refundService);
    }

    @Test
    void cancelTrip_cascadesPaidAndUnpaidBookings() {
        BusTrip trip = trip(BusTripStatus.SCHEDULED);
        when(tripRepository.findByIdAndOperator_IdAndDeletedFalse(tripId, operatorId)).thenReturn(java.util.Optional.of(trip));
        when(operatorService.requireOwned(partner, operatorId)).thenReturn(BusOperator.builder().build());
        when(tripRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toTrip(any())).thenReturn(com.explorenext.booking.dto.response.BusTripResponse.builder()
                .id(tripId).status(BusTripStatus.CANCELLED).build());

        UUID paidId = UUID.randomUUID();
        UUID unpaidId = UUID.randomUUID();
        when(bookingRepository.findByTrip_IdAndDeletedFalse(tripId)).thenReturn(List.of(
                booking(paidId, BusBookingStatus.CONFIRMED),
                booking(unpaidId, BusBookingStatus.REQUESTED)));

        when(refundService.cancelAsPartnerIsolated(eq(PlatformEntityType.BUS), eq(paidId), any(), any(),
                eq(RefundPolicyType.TRIP_CANCELLATION)))
                .thenReturn(CancellationResult.builder()
                        .bookingId(paidId)
                        .refundStatus(RefundStatus.PROCESSING)
                        .refundAmount(new BigDecimal("500"))
                        .alreadyCancelled(false)
                        .build());
        when(refundService.cancelAsPartnerIsolated(eq(PlatformEntityType.BUS), eq(unpaidId), any(), any(),
                eq(RefundPolicyType.TRIP_CANCELLATION)))
                .thenReturn(CancellationResult.builder()
                        .bookingId(unpaidId)
                        .refundStatus(RefundStatus.NOT_REQUIRED)
                        .refundAmount(BigDecimal.ZERO)
                        .alreadyCancelled(false)
                        .build());

        BusTripCancellationResponse result = tripService.cancel(partner, operatorId, tripId);

        assertThat(result.getTrip().getStatus()).isEqualTo(BusTripStatus.CANCELLED);
        assertThat(result.getBookingsFound()).isEqualTo(2);
        assertThat(result.getBookingsCancelled()).isEqualTo(2);
        assertThat(result.getRefundsInitiated()).isEqualTo(1);
        assertThat(result.getRefundsPending()).isEqualTo(1);
        assertThat(result.getMessage()).doesNotContainIgnoringCase("refunded successfully");
        verify(refundService, times(2)).cancelAsPartnerIsolated(any(), any(), any(), any(),
                eq(RefundPolicyType.TRIP_CANCELLATION));
    }

    @Test
    void repeatedTripCancel_isIdempotent() {
        BusTrip trip = trip(BusTripStatus.CANCELLED);
        when(tripRepository.findByIdAndOperator_IdAndDeletedFalse(tripId, operatorId)).thenReturn(java.util.Optional.of(trip));
        when(operatorService.requireOwned(partner, operatorId)).thenReturn(BusOperator.builder().build());
        when(mapper.toTrip(any())).thenReturn(com.explorenext.booking.dto.response.BusTripResponse.builder()
                .id(tripId).status(BusTripStatus.CANCELLED).build());

        UUID bookingId = UUID.randomUUID();
        when(bookingRepository.findByTrip_IdAndDeletedFalse(tripId)).thenReturn(List.of(
                booking(bookingId, BusBookingStatus.CANCELLED)));

        BusTripCancellationResponse result = tripService.cancel(partner, operatorId, tripId);

        assertThat(result.getAlreadyCancelled()).isEqualTo(1);
        verify(refundService, never()).cancelAsPartnerIsolated(any(), any(), any(), any(), any());
        verify(tripRepository, never()).save(any());
    }

    @Test
    void partialProviderFailure_doesNotAbortBatch() {
        BusTrip trip = trip(BusTripStatus.SCHEDULED);
        when(tripRepository.findByIdAndOperator_IdAndDeletedFalse(tripId, operatorId)).thenReturn(java.util.Optional.of(trip));
        when(operatorService.requireOwned(partner, operatorId)).thenReturn(BusOperator.builder().build());
        when(tripRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toTrip(any())).thenReturn(com.explorenext.booking.dto.response.BusTripResponse.builder()
                .id(tripId).status(BusTripStatus.CANCELLED).build());

        UUID ok = UUID.randomUUID();
        UUID fail = UUID.randomUUID();
        when(bookingRepository.findByTrip_IdAndDeletedFalse(tripId)).thenReturn(List.of(
                booking(ok, BusBookingStatus.CONFIRMED),
                booking(fail, BusBookingStatus.CONFIRMED)));

        when(refundService.cancelAsPartnerIsolated(eq(PlatformEntityType.BUS), eq(ok), any(), any(), any()))
                .thenReturn(CancellationResult.builder()
                        .bookingId(ok)
                        .refundStatus(RefundStatus.REFUNDED)
                        .alreadyCancelled(false)
                        .build());
        when(refundService.cancelAsPartnerIsolated(eq(PlatformEntityType.BUS), eq(fail), any(), any(), any()))
                .thenThrow(new RuntimeException("provider down"));

        BusTripCancellationResponse result = tripService.cancel(partner, operatorId, tripId);

        assertThat(result.getFailures()).isEqualTo(1);
        assertThat(result.getBookingsCancelled()).isEqualTo(1);
        assertThat(result.getTrip().getStatus()).isEqualTo(BusTripStatus.CANCELLED);
    }

    private BusTrip trip(BusTripStatus status) {
        BusTrip trip = BusTrip.builder().status(status).build();
        trip.setId(tripId);
        return trip;
    }

    private BusBooking booking(UUID id, BusBookingStatus status) {
        BusBooking b = BusBooking.builder().status(status).build();
        b.setId(id);
        return b;
    }
}
