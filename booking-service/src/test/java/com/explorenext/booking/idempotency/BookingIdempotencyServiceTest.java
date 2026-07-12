package com.explorenext.booking.idempotency;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingIdempotencyServiceTest {

    @Mock BookingIdempotencyRepository repository;

    private BookingIdempotencyService service;

    @BeforeEach
    void setUp() {
        service = new BookingIdempotencyService(repository);
    }

    @Test
    void retryAfterTimeout_returnsOriginalBookingId() {
        UUID userId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        String key = "attempt-1";
        String fp = BookingIdempotencyService.fingerprint("taxi", "op-1");
        when(repository.findByUserIdAndOperationAndIdempotencyKey(
                userId, BookingIdempotencyService.OP_TAXI_CREATE, key))
                .thenReturn(Optional.of(BookingIdempotencyRecord.builder()
                        .userId(userId)
                        .operation(BookingIdempotencyService.OP_TAXI_CREATE)
                        .idempotencyKey(key)
                        .entityType(PlatformEntityType.TAXI)
                        .bookingId(bookingId)
                        .requestFingerprint(fp)
                        .build()));

        Optional<UUID> replay = service.findReplayBookingId(
                userId, BookingIdempotencyService.OP_TAXI_CREATE, key, fp);

        assertThat(replay).contains(bookingId);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void sameKeyDifferentPayload_conflicts() {
        UUID userId = UUID.randomUUID();
        String key = "attempt-1";
        String originalFp = BookingIdempotencyService.fingerprint("pickup-a");
        String differentFp = BookingIdempotencyService.fingerprint("pickup-b");
        when(repository.findByUserIdAndOperationAndIdempotencyKey(
                userId, BookingIdempotencyService.OP_BUS_CREATE, key))
                .thenReturn(Optional.of(BookingIdempotencyRecord.builder()
                        .userId(userId)
                        .operation(BookingIdempotencyService.OP_BUS_CREATE)
                        .idempotencyKey(key)
                        .entityType(PlatformEntityType.BUS)
                        .bookingId(UUID.randomUUID())
                        .requestFingerprint(originalFp)
                        .build()));

        assertThatThrownBy(() -> service.findReplayBookingId(
                userId, BookingIdempotencyService.OP_BUS_CREATE, key, differentFp))
                .isInstanceOf(BookingException.class)
                .satisfies(ex -> {
                    BookingException be = (BookingException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(be.getErrorCode()).isEqualTo("IDEMPOTENCY_KEY_MISMATCH");
                });
    }

    @Test
    void concurrentDuplicateRequests_secondReplaysWinner() {
        UUID userId = UUID.randomUUID();
        UUID winnerBookingId = UUID.randomUUID();
        UUID loserBookingId = UUID.randomUUID();
        String key = "concurrent-key";
        String fp = BookingIdempotencyService.fingerprint("bike", "FULL_DAY");

        when(repository.saveAndFlush(any())).thenAnswer(inv -> {
            BookingIdempotencyRecord record = inv.getArgument(0);
            if (record.getBookingId().equals(loserBookingId)) {
                throw new DataIntegrityViolationException("uq_booking_idempotency_user_op_key");
            }
            return record;
        });
        when(repository.findByUserIdAndOperationAndIdempotencyKey(
                userId, BookingIdempotencyService.OP_BIKE_CREATE, key))
                .thenReturn(Optional.of(BookingIdempotencyRecord.builder()
                        .userId(userId)
                        .operation(BookingIdempotencyService.OP_BIKE_CREATE)
                        .idempotencyKey(key)
                        .entityType(PlatformEntityType.BIKE)
                        .bookingId(winnerBookingId)
                        .requestFingerprint(fp)
                        .build()));

        UUID first = service.recordOrReplay(
                userId, BookingIdempotencyService.OP_BIKE_CREATE, key, fp,
                PlatformEntityType.BIKE, winnerBookingId);
        UUID second = service.recordOrReplay(
                userId, BookingIdempotencyService.OP_BIKE_CREATE, key, fp,
                PlatformEntityType.BIKE, loserBookingId);

        assertThat(first).isEqualTo(winnerBookingId);
        assertThat(second).isEqualTo(winnerBookingId);
    }

    @Test
    void fingerprint_isStableForSameParts() {
        assertThat(BookingIdempotencyService.fingerprint("a", 1, null))
                .isEqualTo(BookingIdempotencyService.fingerprint("a", 1, null));
        assertThat(BookingIdempotencyService.fingerprint("a", 1))
                .isNotEqualTo(BookingIdempotencyService.fingerprint("a", 2));
    }

    @Test
    void requireKey_rejectsBlank() {
        assertThatThrownBy(() -> service.requireKey("  "))
                .isInstanceOf(BookingException.class)
                .satisfies(ex -> {
                    BookingException be = (BookingException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("IDEMPOTENCY_KEY_REQUIRED");
                });
    }

    @Test
    void lodgingOps_fingerprintStable() {
        assertThat(BookingIdempotencyService.OP_HOTEL_CREATE).isEqualTo("HOTEL_CREATE");
        assertThat(BookingIdempotencyService.OP_HOSTEL_CREATE).isEqualTo("HOSTEL_CREATE");
        assertThat(BookingIdempotencyService.OP_HOUSE_CREATE).isEqualTo("HOUSE_CREATE");
        assertThat(BookingIdempotencyService.fingerprint("room", "2026-08-01"))
                .isEqualTo(BookingIdempotencyService.fingerprint("room", "2026-08-01"));
    }
}
