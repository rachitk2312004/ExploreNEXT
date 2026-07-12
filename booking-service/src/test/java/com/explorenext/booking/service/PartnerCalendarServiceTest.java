package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.PartnerCalendarEventResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.BusTripStatus;
import com.explorenext.booking.enums.HotelBookingStatus;
import com.explorenext.booking.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PartnerCalendarServiceTest {

    @Mock HotelBookingRepository hotelBookingRepository;
    @Mock HostelBookingRepository hostelBookingRepository;
    @Mock HouseBookingRepository houseBookingRepository;
    @Mock BikeBookingRepository bikeBookingRepository;
    @Mock CarBookingRepository carBookingRepository;
    @Mock TaxiBookingRepository taxiBookingRepository;
    @Mock BusTripRepository busTripRepository;

    private PartnerCalendarService service;
    private Partner partner;
    private UUID partnerId;

    @BeforeEach
    void setUp() {
        service = new PartnerCalendarService(
                hotelBookingRepository, hostelBookingRepository, houseBookingRepository,
                bikeBookingRepository, carBookingRepository, taxiBookingRepository, busTripRepository);
        partnerId = UUID.randomUUID();
        partner = Partner.builder().userId(UUID.randomUUID()).businessName("Test").build();
        partner.setId(partnerId);
    }

    @Test
    void aggregatesMultipleVerticals_forPartnerOnly() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        LocalDate to = LocalDate.of(2026, 8, 1);
        UUID hotelBookingId = UUID.randomUUID();
        UUID hotelId = UUID.randomUUID();

        HotelBooking hotel = HotelBooking.builder()
                .partnerId(partnerId)
                .hotelId(hotelId)
                .roomId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .status(HotelBookingStatus.CONFIRMED)
                .checkIn(LocalDate.of(2026, 7, 10))
                .checkOut(LocalDate.of(2026, 7, 12))
                .build();
        hotel.setId(hotelBookingId);

        BusRoute route = BusRoute.builder().origin("Delhi").destination("Manali").build();
        BusOperator op = new BusOperator();
        op.setId(UUID.randomUUID());
        BusTrip trip = BusTrip.builder()
                .partnerId(partnerId)
                .route(route)
                .operator(op)
                .status(BusTripStatus.SCHEDULED)
                .departureAt(Instant.parse("2026-07-15T03:30:00Z"))
                .arrivalAt(Instant.parse("2026-07-15T12:00:00Z"))
                .build();
        trip.setId(UUID.randomUUID());

        when(hotelBookingRepository.findPartnerOverlapping(partnerId, from, to)).thenReturn(List.of(hotel));
        when(hostelBookingRepository.findPartnerOverlapping(partnerId, from, to)).thenReturn(List.of());
        when(houseBookingRepository.findPartnerOverlapping(partnerId, from, to)).thenReturn(List.of());
        when(bikeBookingRepository.findPartnerOverlapping(eq(partnerId), any(), any())).thenReturn(List.of());
        when(carBookingRepository.findPartnerOverlapping(eq(partnerId), any(), any())).thenReturn(List.of());
        when(taxiBookingRepository.findPartnerOverlapping(eq(partnerId), any(), any())).thenReturn(List.of());
        when(busTripRepository.findPartnerOverlapping(eq(partnerId), any(), any())).thenReturn(List.of(trip));

        List<PartnerCalendarEventResponse> events = service.events(partner, from, to);

        assertThat(events).hasSize(2);
        assertThat(events).extracting(PartnerCalendarEventResponse::getVertical)
                .containsExactlyInAnyOrder("HOTEL", "BUS_TRIP");
        PartnerCalendarEventResponse stay = events.stream().filter(e -> e.isAllDay()).findFirst().orElseThrow();
        assertThat(stay.getStartDate()).isEqualTo(LocalDate.of(2026, 7, 10));
        assertThat(stay.getEndDate()).isEqualTo(LocalDate.of(2026, 7, 12));
        assertThat(stay.getTitle()).doesNotContain("@");
        assertThat(stay.getHref()).contains(hotelId.toString());
    }

    @Test
    void emptyRange_returnsEmpty() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        LocalDate to = LocalDate.of(2026, 8, 1);
        when(hotelBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(hostelBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(houseBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(bikeBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(carBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(taxiBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(busTripRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());

        assertThat(service.events(partner, from, to)).isEmpty();
    }

    @Test
    void multiDayStay_usesExclusiveCheckout() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        LocalDate to = LocalDate.of(2026, 8, 1);
        HotelBooking hotel = HotelBooking.builder()
                .partnerId(partnerId)
                .hotelId(UUID.randomUUID())
                .roomId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .status(HotelBookingStatus.CONFIRMED)
                .checkIn(LocalDate.of(2026, 7, 5))
                .checkOut(LocalDate.of(2026, 7, 8))
                .build();
        hotel.setId(UUID.randomUUID());

        when(hotelBookingRepository.findPartnerOverlapping(partnerId, from, to)).thenReturn(List.of(hotel));
        when(hostelBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(houseBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(bikeBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(carBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(taxiBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(busTripRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());

        PartnerCalendarEventResponse e = service.events(partner, from, to).get(0);
        // touches 5,6,7 — not checkout day 8
        assertThat(e.getEndDate()).isEqualTo(LocalDate.of(2026, 7, 8));
        assertThat(e.isAllDay()).isTrue();
    }

    @Test
    void timezoneWindow_usesAsiaKolkata() {
        LocalDate from = LocalDate.of(2026, 7, 11);
        LocalDate to = LocalDate.of(2026, 7, 12);
        ZoneId zone = PartnerCalendarService.PARTNER_ZONE;
        Instant expectedStart = from.atStartOfDay(zone).toInstant();
        Instant expectedEnd = to.atStartOfDay(zone).toInstant();

        when(hotelBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(hostelBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(houseBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(bikeBookingRepository.findPartnerOverlapping(eq(partnerId), eq(expectedStart), eq(expectedEnd)))
                .thenReturn(List.of());
        when(carBookingRepository.findPartnerOverlapping(eq(partnerId), eq(expectedStart), eq(expectedEnd)))
                .thenReturn(List.of());
        when(taxiBookingRepository.findPartnerOverlapping(eq(partnerId), eq(expectedStart), eq(expectedEnd)))
                .thenReturn(List.of());
        when(busTripRepository.findPartnerOverlapping(eq(partnerId), eq(expectedStart), eq(expectedEnd)))
                .thenReturn(List.of());

        assertThat(service.events(partner, from, to)).isEmpty();
    }

    @Test
    void rejectsInvalidRange() {
        assertThatThrownBy(() -> service.events(partner, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 7, 1)))
                .hasMessageContaining("to must be after from");
    }

    @Test
    void cancelledStay_excluded() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        LocalDate to = LocalDate.of(2026, 8, 1);
        HotelBooking hotel = HotelBooking.builder()
                .partnerId(partnerId)
                .hotelId(UUID.randomUUID())
                .roomId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .status(HotelBookingStatus.CANCELLED)
                .checkIn(LocalDate.of(2026, 7, 10))
                .checkOut(LocalDate.of(2026, 7, 12))
                .build();
        hotel.setId(UUID.randomUUID());

        when(hotelBookingRepository.findPartnerOverlapping(partnerId, from, to)).thenReturn(List.of(hotel));
        when(hostelBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(houseBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(bikeBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(carBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(taxiBookingRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());
        when(busTripRepository.findPartnerOverlapping(any(), any(), any())).thenReturn(List.of());

        assertThat(service.events(partner, from, to)).isEmpty();
    }
}
