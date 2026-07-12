package com.explorenext.booking.service;

import com.explorenext.booking.entity.BusBooking;
import com.explorenext.booking.entity.BusTrip;
import com.explorenext.booking.enums.BusBookingStatus;
import com.explorenext.booking.finance.checkout.BookingCheckoutService;
import com.explorenext.booking.idempotency.BookingIdempotencyService;
import com.explorenext.booking.platform.service.CancellationRefundService;
import com.explorenext.booking.repository.BusBookingRepository;
import com.explorenext.booking.repository.BusBookingSeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusBookingCancelInventoryTest {

    @Mock BusBookingRepository bookingRepository;
    @Mock BusBookingSeatRepository seatRepository;
    @Mock BusTripService tripService;
    @Mock BusFareService fareService;
    @Mock BusMapper mapper;
    @Mock BookingCheckoutService bookingCheckoutService;
    @Mock BookingIdempotencyService bookingIdempotencyService;
    @Mock ObjectProvider<CancellationRefundService> cancellationRefundService;

    private BusBookingService service;
    private UUID bookingId;

    @BeforeEach
    void setUp() {
        service = new BusBookingService(
                bookingRepository, seatRepository, tripService, fareService, mapper,
                bookingCheckoutService, bookingIdempotencyService, cancellationRefundService);
        bookingId = UUID.randomUUID();
    }

    @Test
    void cancelInventory_releasesSeatsOnce_andIsIdempotent() {
        BusTrip trip = BusTrip.builder()
                .totalSeats(40)
                .availableSeats(38)
                .departureAt(Instant.now().plus(2, ChronoUnit.DAYS))
                .build();
        trip.setId(UUID.randomUUID());
        BusBooking booking = BusBooking.builder()
                .status(BusBookingStatus.CONFIRMED)
                .passengerCount(2)
                .trip(trip)
                .build();
        booking.setId(bookingId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.cancelInventoryOnly(bookingId, "[TRIP_CANCEL] first", true)).isTrue();
        assertThat(trip.getAvailableSeats()).isEqualTo(40);
        verify(seatRepository, times(1)).deleteByBooking_Id(bookingId);

        // Second call sees CANCELLED status
        assertThat(service.cancelInventoryOnly(bookingId, "[TRIP_CANCEL] retry", true)).isFalse();
        assertThat(trip.getAvailableSeats()).isEqualTo(40);
        verify(seatRepository, times(1)).deleteByBooking_Id(bookingId);
    }
}
