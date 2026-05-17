package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.BookingStatus;
import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.enums.PaymentStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookingRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryAvailabilityRepository availabilityRepository;
    private final PaymentRepository paymentRepository;
    private final BookingLockService lockService;
    private final BookingMapper mapper;
    private final NotificationService notificationService;
    private final AvailabilitySyncService availabilitySyncService;

    public AvailabilityCheckResponse checkAvailability(ReserveBookingRequest req) {
        Inventory inventory = inventoryRepository.findByIdAndDeletedFalse(req.getInventoryId())
                .orElseThrow(() -> new BookingException("Inventory not found", HttpStatus.NOT_FOUND));
        if (inventory.getStatus() != InventoryStatus.ACTIVE) {
            return AvailabilityCheckResponse.builder()
                    .inventoryId(inventory.getId())
                    .available(false)
                    .message("Inventory not active")
                    .build();
        }
        List<InventoryAvailability> slots = availabilityRepository.findAvailableSlots(
                inventory.getId(), req.getCheckIn(), req.getCheckOut(), req.getQuantity());
        boolean available = !slots.isEmpty();
        BigDecimal unitPrice = slots.isEmpty() ? inventory.getBasePrice()
                : slots.getFirst().getPriceOverride() != null ? slots.getFirst().getPriceOverride() : inventory.getBasePrice();
        BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(req.getQuantity()));
        int availableUnits = slots.stream().mapToInt(s -> s.getTotalUnits() - s.getBookedUnits()).max().orElse(0);
        return AvailabilityCheckResponse.builder()
                .inventoryId(inventory.getId())
                .available(available)
                .availableUnits(availableUnits)
                .estimatedTotal(total)
                .message(available ? "Available" : "No slots available for selected dates")
                .build();
    }

    @Transactional
    public BookingResponse reserve(ReserveBookingRequest req, UUID userId) {
        AvailabilityCheckResponse check = checkAvailability(req);
        if (!check.isAvailable()) {
            throw new BookingException(check.getMessage(), HttpStatus.CONFLICT);
        }
        Inventory inventory = inventoryRepository.findByIdAndDeletedFalse(req.getInventoryId())
                .orElseThrow(() -> new BookingException("Inventory not found", HttpStatus.NOT_FOUND));
        String lockKey = lockService.acquireLock(inventory.getId(), userId);
        try {
            inventory.setVersion(inventory.getVersion());
            inventoryRepository.saveAndFlush(inventory);
        } catch (ObjectOptimisticLockingFailureException e) {
            lockService.releaseLock(lockKey);
            throw new BookingException("Inventory was modified, please retry", HttpStatus.CONFLICT);
        }
        BigDecimal unitPrice = check.getEstimatedTotal().divide(BigDecimal.valueOf(req.getQuantity()));
        Booking booking = Booking.builder()
                .userId(userId)
                .status(BookingStatus.PENDING)
                .totalAmount(check.getEstimatedTotal())
                .checkIn(req.getCheckIn())
                .checkOut(req.getCheckOut())
                .guestCount(req.getGuestCount())
                .notes(req.getNotes())
                .lockKey(lockKey)
                .build();
        BookingItem item = BookingItem.builder()
                .booking(booking)
                .inventory(inventory)
                .quantity(req.getQuantity())
                .unitPrice(unitPrice)
                .subtotal(check.getEstimatedTotal())
                .slotStart(req.getCheckIn())
                .slotEnd(req.getCheckOut())
                .build();
        booking.getItems().add(item);
        Booking saved = bookingRepository.save(booking);
        availabilitySyncService.publishBookingUpdate(saved.getId(), mapper.toBooking(saved));
        return mapper.toBooking(saved);
    }

    @Transactional
    public BookingResponse confirm(UUID bookingId, ConfirmBookingRequest req, UUID userId) {
        Booking booking = requireUserBooking(bookingId, userId);
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BookingException("Booking is not pending", HttpStatus.BAD_REQUEST);
        }
        reserveInventoryUnits(booking);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setConfirmedAt(Instant.now());
        lockService.releaseLock(booking.getLockKey());
        booking.setLockKey(null);
        Payment payment = Payment.builder()
                .booking(booking)
                .amount(booking.getTotalAmount())
                .status(PaymentStatus.COMPLETED)
                .paymentMethod(req.getPaymentMethod())
                .transactionRef(req.getTransactionRef())
                .paidAt(Instant.now())
                .build();
        booking.getPayments().add(payment);
        paymentRepository.save(payment);
        Booking saved = bookingRepository.save(booking);
        notificationService.notify(userId, NotificationType.BOOKING_CONFIRMED,
                "Booking confirmed", "Your booking has been confirmed.", saved.getId());
        availabilitySyncService.publishBookingUpdate(saved.getId(), mapper.toBooking(saved));
        return mapper.toBooking(saved);
    }

    @Transactional
    public BookingResponse cancel(UUID bookingId, CancelBookingRequest req, UUID userId) {
        Booking booking = requireUserBooking(bookingId, userId);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingException("Booking already cancelled", HttpStatus.BAD_REQUEST);
        }
        if (booking.getStatus() == BookingStatus.PENDING) {
            lockService.releaseLock(booking.getLockKey());
            booking.setLockKey(null);
        } else if (booking.getStatus() == BookingStatus.CONFIRMED) {
            releaseInventoryUnits(booking);
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(Instant.now());
        booking.setCancellationReason(req.getReason());
        Booking saved = bookingRepository.save(booking);
        notificationService.notify(userId, NotificationType.BOOKING_CANCELLED,
                "Booking cancelled", req.getReason(), saved.getId());
        availabilitySyncService.publishBookingUpdate(saved.getId(), mapper.toBooking(saved));
        return mapper.toBooking(saved);
    }

    public PageResponse<BookingResponse> history(UUID userId, int page, int size) {
        var result = bookingRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId,
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return PageResponse.from(result.map(mapper::toBooking));
    }

    public BookingResponse getById(UUID bookingId, UUID userId) {
        return mapper.toBooking(requireUserBooking(bookingId, userId));
    }

    /**
     * Used by social-service to verify a user may post a verified place review for a booking.
     */
    public boolean isEligibleForVerifiedReview(UUID bookingId, UUID userId) {
        Booking booking = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            return false;
        }
        return booking.getStatus() == BookingStatus.CONFIRMED
                || booking.getStatus() == BookingStatus.COMPLETED;
    }

    private void reserveInventoryUnits(Booking booking) {
        for (BookingItem item : booking.getItems()) {
            List<InventoryAvailability> slots = availabilityRepository.findAvailableSlots(
                    item.getInventory().getId(), item.getSlotStart(), item.getSlotEnd(), item.getQuantity());
            if (slots.isEmpty()) {
                throw new BookingException("Availability changed", HttpStatus.CONFLICT);
            }
            InventoryAvailability slot = slots.getFirst();
            slot.setBookedUnits(slot.getBookedUnits() + item.getQuantity());
            availabilityRepository.save(slot);
            availabilitySyncService.publishInventorySlots(item.getInventory().getId(),
                    availabilityRepository.findByInventoryIdAndDeletedFalseOrderBySlotStartAsc(item.getInventory().getId()));
        }
    }

    private void releaseInventoryUnits(Booking booking) {
        for (BookingItem item : booking.getItems()) {
            List<InventoryAvailability> slots = availabilityRepository.findByInventoryIdAndDeletedFalseOrderBySlotStartAsc(
                    item.getInventory().getId());
            slots.stream()
                    .filter(s -> s.getSlotStart().equals(item.getSlotStart()) && s.getSlotEnd().equals(item.getSlotEnd()))
                    .findFirst()
                    .ifPresent(s -> {
                        s.setBookedUnits(Math.max(0, s.getBookedUnits() - item.getQuantity()));
                        availabilityRepository.save(s);
                    });
        }
    }

    private Booking requireUserBooking(UUID bookingId, UUID userId) {
        Booking booking = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw new BookingException("Not authorized", HttpStatus.FORBIDDEN);
        }
        return booking;
    }
}
