package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.ConfirmBookingRequest;
import com.explorenext.booking.dto.request.ReserveBookingRequest;
import com.explorenext.booking.dto.response.BookingResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.BookingStatus;
import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.enums.InventoryType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private InventoryAvailabilityRepository availabilityRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AvailabilitySyncService availabilitySyncService;

    private BookingService bookingService;
    private BookingLockService lockService;
    private BookingMapper mapper;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getBooking().setLockTtlMinutes(15);
        props.getBooking().setLockKeyPrefix("booking:lock:");
        lockService = new BookingLockService(new InMemoryDistributedLockClient(), props);
        mapper = new BookingMapper();
        bookingService = new BookingService(bookingRepository, inventoryRepository, availabilityRepository,
                paymentRepository, lockService, mapper, notificationService, availabilitySyncService);
    }

    @Test
    void checkAvailability_whenNoSlots_returnsUnavailable() {
        UUID inventoryId = UUID.randomUUID();
        Inventory inventory = activeInventory(inventoryId);
        when(inventoryRepository.findByIdAndDeletedFalse(inventoryId)).thenReturn(Optional.of(inventory));
        when(availabilityRepository.findAvailableSlots(any(), any(), any(), anyInt())).thenReturn(List.of());

        ReserveBookingRequest req = reserveRequest(inventoryId);
        var result = bookingService.checkAvailability(req);

        assertThat(result.isAvailable()).isFalse();
    }

    @Test
    void reserve_acquiresLockAndCreatesPendingBooking() {
        UUID inventoryId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Inventory inventory = activeInventory(inventoryId);
        when(inventoryRepository.findByIdAndDeletedFalse(inventoryId)).thenReturn(Optional.of(inventory));
        InventoryAvailability slot = InventoryAvailability.builder()
                .inventory(inventory)
                .slotStart(Instant.parse("2026-06-01T10:00:00Z"))
                .slotEnd(Instant.parse("2026-06-03T10:00:00Z"))
                .totalUnits(5)
                .bookedUnits(0)
                .build();
        when(availabilityRepository.findAvailableSlots(any(), any(), any(), anyInt())).thenReturn(List.of(slot));
        when(inventoryRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(bookingRepository.save(any())).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(UUID.randomUUID());
            return b;
        });

        ReserveBookingRequest req = reserveRequest(inventoryId);
        BookingResponse response = bookingService.reserve(req, userId);

        assertThat(response.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(lockService.isLocked(inventoryId)).isTrue();
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void confirm_releasesLockAndSetsConfirmed() {
        UUID userId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        Inventory inventory = activeInventory(UUID.randomUUID());
        Booking booking = Booking.builder()
                .userId(userId)
                .status(BookingStatus.PENDING)
                .totalAmount(new BigDecimal("5000"))
                .checkIn(Instant.parse("2026-06-01T10:00:00Z"))
                .checkOut(Instant.parse("2026-06-03T10:00:00Z"))
                .lockKey(lockService.lockKey(inventory.getId()))
                .build();
        booking.setId(bookingId);
        lockService.acquireLock(inventory.getId(), userId);
        BookingItem item = BookingItem.builder()
                .booking(booking)
                .inventory(inventory)
                .quantity(1)
                .unitPrice(new BigDecimal("5000"))
                .subtotal(new BigDecimal("5000"))
                .slotStart(booking.getCheckIn())
                .slotEnd(booking.getCheckOut())
                .build();
        booking.getItems().add(item);

        when(bookingRepository.findByIdAndDeletedFalse(bookingId)).thenReturn(Optional.of(booking));
        when(availabilityRepository.findAvailableSlots(any(), any(), any(), anyInt()))
                .thenReturn(List.of(InventoryAvailability.builder()
                        .inventory(inventory)
                        .slotStart(item.getSlotStart())
                        .slotEnd(item.getSlotEnd())
                        .totalUnits(5)
                        .bookedUnits(0)
                        .build()));
        when(availabilityRepository.findByInventoryIdAndDeletedFalseOrderBySlotStartAsc(any()))
                .thenReturn(List.of());
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ConfirmBookingRequest confirmReq = new ConfirmBookingRequest();
        confirmReq.setPaymentMethod("CARD");
        confirmReq.setTransactionRef("TXN1");
        BookingResponse response = bookingService.confirm(bookingId, confirmReq, userId);

        assertThat(response.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(lockService.isLocked(inventory.getId())).isFalse();
    }

    @Test
    void reserve_whenUnavailable_throwsConflict() {
        UUID inventoryId = UUID.randomUUID();
        when(inventoryRepository.findByIdAndDeletedFalse(inventoryId))
                .thenReturn(Optional.of(activeInventory(inventoryId)));
        when(availabilityRepository.findAvailableSlots(any(), any(), any(), anyInt())).thenReturn(List.of());

        assertThatThrownBy(() -> bookingService.reserve(reserveRequest(inventoryId), UUID.randomUUID()))
                .isInstanceOf(BookingException.class);
    }

    private static ReserveBookingRequest reserveRequest(UUID inventoryId) {
        ReserveBookingRequest req = new ReserveBookingRequest();
        req.setInventoryId(inventoryId);
        req.setCheckIn(Instant.parse("2026-06-01T10:00:00Z"));
        req.setCheckOut(Instant.parse("2026-06-03T10:00:00Z"));
        req.setQuantity(1);
        req.setGuestCount(2);
        return req;
    }

    private static Inventory activeInventory(UUID id) {
        Partner partner = Partner.builder().build();
        partner.setId(UUID.randomUUID());
        Inventory inventory = Inventory.builder()
                .partner(partner)
                .name("Test Hotel")
                .slug("test-hotel")
                .inventoryType(InventoryType.HOTEL_ROOM)
                .status(InventoryStatus.ACTIVE)
                .city("Jaipur")
                .basePrice(new BigDecimal("2500"))
                .capacity(10)
                .version(0L)
                .build();
        inventory.setId(id);
        return inventory;
    }
}
