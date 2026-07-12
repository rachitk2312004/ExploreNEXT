package com.explorenext.booking.finance.checkout;

import com.explorenext.booking.dto.request.ConfirmBookingRequest;
import com.explorenext.booking.enums.*;
import com.explorenext.booking.finance.entity.FinanceOrder;
import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.repository.FinanceOrderRepository;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.enums.HostelBookingType;
import com.explorenext.booking.repository.*;
import com.explorenext.booking.service.BookingService;
import com.explorenext.booking.service.HostelAvailabilityService;
import com.explorenext.booking.service.HouseAvailabilityService;
import com.explorenext.booking.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Confirms or releases vertical bookings when finance payments complete, fail, or expire.
 * Inventory is held while status is PENDING/REQUESTED and released on EXPIRED/CANCELLED.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookingPaymentBridge {
    private final FinanceOrderRepository orderRepository;
    private final HotelBookingRepository hotelBookingRepository;
    private final HostelBookingRepository hostelBookingRepository;
    private final HouseBookingRepository houseBookingRepository;
    private final TaxiBookingRepository taxiBookingRepository;
    private final BusBookingRepository busBookingRepository;
    private final BikeBookingRepository bikeBookingRepository;
    private final CarBookingRepository carBookingRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final NotificationService notificationService;
    private final HostelAvailabilityService hostelAvailabilityService;
    private final HouseAvailabilityService houseAvailabilityService;
    private final BusBookingSeatRepository busBookingSeatRepository;

    @Transactional
    public void onPaymentCaptured(FinancePayment payment) {
        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(payment.getOrderId()).orElse(null);
        if (order == null) {
            return;
        }
        confirmBooking(order.getEntityType(), order.getBookingId(),
                payment.getProviderPaymentId() != null ? payment.getProviderPaymentId() : payment.getId().toString(),
                payment.getUserId());
    }

    @Transactional
    public void onPaymentFailedOrCancelled(FinancePayment payment, String reason) {
        FinanceOrder order = orderRepository.findByIdAndDeletedFalse(payment.getOrderId()).orElse(null);
        if (order == null) {
            return;
        }
        releaseBooking(order.getEntityType(), order.getBookingId(),
                reason != null ? reason : "Payment failed");
    }

    private void confirmBooking(PlatformEntityType type, UUID bookingId, String paymentRef, UUID userId) {
        switch (type) {
            case HOTEL -> hotelBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == HotelBookingStatus.PENDING) {
                    b.setStatus(HotelBookingStatus.CONFIRMED);
                    b.setConfirmedAt(Instant.now());
                    b.setHoldExpiresAt(null);
                    hotelBookingRepository.save(b);
                    notifyConfirmed(b.getUserId(), b.getId(), "Your hotel stay is confirmed.");
                }
            });
            case HOSTEL -> hostelBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == HotelBookingStatus.PENDING) {
                    b.setStatus(HotelBookingStatus.CONFIRMED);
                    b.setConfirmedAt(Instant.now());
                    b.setHoldExpiresAt(null);
                    hostelBookingRepository.save(b);
                    notifyConfirmed(b.getUserId(), b.getId(), "Your hostel stay is confirmed.");
                }
            });
            case HOUSE -> houseBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == HotelBookingStatus.PENDING) {
                    b.setStatus(HotelBookingStatus.CONFIRMED);
                    b.setConfirmedAt(Instant.now());
                    b.setHoldExpiresAt(null);
                    houseBookingRepository.save(b);
                    notifyConfirmed(b.getUserId(), b.getId(), "Your homestay is confirmed.");
                }
            });
            case TAXI -> taxiBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                // REQUESTED = awaiting payment; ACCEPTED = paid, awaiting operator assignment
                if (b.getStatus() == RideStatus.REQUESTED) {
                    b.setStatus(RideStatus.ACCEPTED);
                    taxiBookingRepository.save(b);
                    notifyConfirmed(b.getUserId(), b.getId(), "Your taxi payment is confirmed.");
                }
            });
            case BUS -> busBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == BusBookingStatus.REQUESTED) {
                    b.setStatus(BusBookingStatus.CONFIRMED);
                    busBookingRepository.save(b);
                    notifyConfirmed(b.getUserId(), b.getId(), "Your bus seats are confirmed.");
                }
            });
            case BIKE -> bikeBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == BikeBookingStatus.REQUESTED) {
                    b.setStatus(BikeBookingStatus.CONFIRMED);
                    bikeBookingRepository.save(b);
                    notifyConfirmed(b.getUserId(), b.getId(), "Your bike rental is confirmed.");
                }
            });
            case CAR -> carBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == CarBookingStatus.REQUESTED) {
                    b.setStatus(CarBookingStatus.CONFIRMED);
                    carBookingRepository.save(b);
                    notifyConfirmed(b.getUserId(), b.getId(), "Your car rental is confirmed.");
                }
            });
            default -> bookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == BookingStatus.PENDING) {
                    ConfirmBookingRequest req = new ConfirmBookingRequest();
                    req.setPaymentMethod("RAZORPAY");
                    req.setTransactionRef(paymentRef);
                    try {
                        bookingService.confirm(bookingId, req, userId);
                    } catch (Exception ex) {
                        log.warn("Legacy inventory confirm failed for {}: {}", bookingId, ex.getMessage());
                    }
                }
            });
        }
        log.info("Confirmed {} booking {} after payment", type, bookingId);
    }

    private void releaseBooking(PlatformEntityType type, UUID bookingId, String reason) {
        switch (type) {
            case HOTEL -> hotelBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == HotelBookingStatus.PENDING) {
                    b.setStatus(HotelBookingStatus.EXPIRED);
                    b.setCancellationReason(reason);
                    b.setCancelledAt(Instant.now());
                    hotelBookingRepository.save(b);
                    notifyExpired(b.getUserId(), b.getId(), reason);
                }
            });
            case HOSTEL -> hostelBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == HotelBookingStatus.PENDING) {
                    b.setStatus(HotelBookingStatus.EXPIRED);
                    b.setCancellationReason(reason);
                    b.setCancelledAt(Instant.now());
                    if (b.getBookingType() == HostelBookingType.BED) {
                        hostelAvailabilityService.releaseBeds(b.getId());
                    }
                    hostelBookingRepository.save(b);
                    notifyExpired(b.getUserId(), b.getId(), reason);
                }
            });
            case HOUSE -> houseBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == HotelBookingStatus.PENDING) {
                    b.setStatus(HotelBookingStatus.EXPIRED);
                    b.setCancellationReason(reason);
                    b.setCancelledAt(Instant.now());
                    houseAvailabilityService.releaseDates(b.getId());
                    houseBookingRepository.save(b);
                    notifyExpired(b.getUserId(), b.getId(), reason);
                }
            });
            case TAXI -> taxiBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == RideStatus.REQUESTED) {
                    b.setStatus(RideStatus.CANCELLED);
                    taxiBookingRepository.save(b);
                    notifyExpired(b.getUserId(), b.getId(), reason);
                }
            });
            case BUS -> busBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == BusBookingStatus.REQUESTED) {
                    int seats = b.getPassengerCount();
                    b.setStatus(BusBookingStatus.CANCELLED);
                    b.setCancelledAt(Instant.now());
                    b.setCancellationReason(reason);
                    busBookingRepository.save(b);
                    busBookingSeatRepository.deleteByBooking_Id(bookingId);
                    if (b.getTrip() != null) {
                        b.getTrip().setAvailableSeats(b.getTrip().getAvailableSeats() + seats);
                    }
                    notifyExpired(b.getUserId(), b.getId(), reason);
                }
            });
            case BIKE -> bikeBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == BikeBookingStatus.REQUESTED) {
                    b.setStatus(BikeBookingStatus.CANCELLED);
                    bikeBookingRepository.save(b);
                    notifyExpired(b.getUserId(), b.getId(), reason);
                }
            });
            case CAR -> carBookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == CarBookingStatus.REQUESTED) {
                    b.setStatus(CarBookingStatus.CANCELLED);
                    carBookingRepository.save(b);
                    notifyExpired(b.getUserId(), b.getId(), reason);
                }
            });
            default -> bookingRepository.findByIdAndDeletedFalse(bookingId).ifPresent(b -> {
                if (b.getStatus() == BookingStatus.PENDING) {
                    b.setStatus(BookingStatus.CANCELLED);
                    bookingRepository.save(b);
                    notifyExpired(b.getUserId(), b.getId(), reason);
                }
            });
        }
        log.info("Released {} booking {} ({})", type, bookingId, reason);
    }

    private void notifyConfirmed(UUID userId, UUID bookingId, String body) {
        notificationService.notify(userId, NotificationType.BOOKING_CONFIRMED,
                "Booking confirmed", body, bookingId);
    }

    private void notifyExpired(UUID userId, UUID bookingId, String reason) {
        notificationService.notify(userId, NotificationType.BOOKING_CANCELLED,
                "Booking expired", reason, bookingId);
    }
}
