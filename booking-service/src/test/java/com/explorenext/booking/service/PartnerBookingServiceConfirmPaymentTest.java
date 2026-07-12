package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.PartnerBookingStatusRequest;
import com.explorenext.booking.entity.Booking;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.BookingStatus;
import com.explorenext.booking.enums.PartnerStatus;
import com.explorenext.booking.enums.PartnerType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.BookingRepository;
import com.explorenext.booking.repository.InventoryAvailabilityRepository;
import com.explorenext.booking.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PartnerBookingServiceConfirmPaymentTest {

    @Mock BookingRepository bookingRepository;
    @Mock InventoryAvailabilityRepository availabilityRepository;
    @Mock BookingLockService lockService;
    @Mock BookingMapper mapper;
    @Mock NotificationService notificationService;
    @Mock AvailabilitySyncService availabilitySyncService;
    @Mock PartnerEarningsService partnerEarningsService;

    @InjectMocks PartnerBookingService partnerBookingService;

    @Test
    void confirm_unpaidBooking_rejected_doesNotForgePayment() {
        Partner partner = Partner.builder()
                .userId(UUID.randomUUID())
                .businessName("P")
                .partnerType(PartnerType.HOTEL_OWNER)
                .status(PartnerStatus.APPROVED)
                .build();
        partner.setId(UUID.randomUUID());

        Booking booking = Booking.builder()
                .userId(UUID.randomUUID())
                .status(BookingStatus.PENDING)
                .totalAmount(new BigDecimal("1000"))
                .currency("INR")
                .checkIn(Instant.now())
                .checkOut(Instant.now().plusSeconds(86400))
                .guestCount(1)
                .items(new ArrayList<>())
                .payments(new ArrayList<>())
                .build();
        booking.setId(UUID.randomUUID());

        when(bookingRepository.findByIdAndPartnerId(booking.getId(), partner.getId()))
                .thenReturn(Optional.of(booking));

        PartnerBookingStatusRequest req = new PartnerBookingStatusRequest();
        req.setStatus(BookingStatus.CONFIRMED);

        assertThatThrownBy(() -> partnerBookingService.updateStatus(partner, booking.getId(), req, partner.getUserId()))
                .isInstanceOf(BookingException.class)
                .hasMessageContaining("unpaid");

        verify(bookingRepository, never()).save(any());
    }
}
