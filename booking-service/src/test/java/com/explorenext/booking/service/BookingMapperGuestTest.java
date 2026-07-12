package com.explorenext.booking.service;

import com.explorenext.booking.entity.Booking;
import com.explorenext.booking.enums.BookingStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingMapperGuestTest {

    @Mock AuthInternalClient authInternalClient;
    @InjectMocks BookingMapper mapper;

    @Test
    void toPartnerBooking_usesAuthFullNameAndEmail() {
        UUID userId = UUID.randomUUID();
        Booking booking = Booking.builder()
                .status(BookingStatus.CONFIRMED)
                .totalAmount(new BigDecimal("500"))
                .currency("INR")
                .checkIn(Instant.parse("2026-07-01T10:00:00Z"))
                .checkOut(Instant.parse("2026-07-02T10:00:00Z"))
                .guestCount(2)
                .userId(userId)
                .items(new ArrayList<>())
                .build();
        booking.setId(UUID.randomUUID());

        when(authInternalClient.getUserSummary(userId))
                .thenReturn(new AuthInternalClient.UserSummary("Priya Sharma", "priya@example.com"));

        var response = mapper.toPartnerBooking(booking);

        assertThat(response.getGuestName()).isEqualTo("Priya Sharma");
        assertThat(response.getGuestEmail()).isEqualTo("priya@example.com");
        assertThat(response.getGuestUserId()).isEqualTo(userId);
    }

    @Test
    void toPartnerBooking_fallsBackWhenAuthUnavailable() {
        UUID userId = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        Booking booking = Booking.builder()
                .status(BookingStatus.PENDING)
                .totalAmount(new BigDecimal("100"))
                .currency("INR")
                .checkIn(Instant.now())
                .checkOut(Instant.now())
                .guestCount(1)
                .userId(userId)
                .items(new ArrayList<>())
                .build();
        booking.setId(UUID.randomUUID());

        when(authInternalClient.getUserSummary(userId)).thenReturn(null);

        var response = mapper.toPartnerBooking(booking);

        assertThat(response.getGuestName()).isEqualTo("Traveler aaaaaaaa");
        assertThat(response.getGuestEmail()).isNull();
    }
}
