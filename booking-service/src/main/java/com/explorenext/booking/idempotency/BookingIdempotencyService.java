package com.explorenext.booking.idempotency;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Enforces booking-create idempotency: same user + operation + key returns the original
 * booking; same key with a different payload is rejected.
 */
@Service
@RequiredArgsConstructor
public class BookingIdempotencyService {

    public static final String OP_TAXI_CREATE = "TAXI_CREATE";
    public static final String OP_BUS_CREATE = "BUS_CREATE";
    public static final String OP_BIKE_CREATE = "BIKE_CREATE";
    public static final String OP_CAR_CREATE = "CAR_CREATE";
    public static final String OP_HOTEL_CREATE = "HOTEL_CREATE";
    public static final String OP_HOSTEL_CREATE = "HOSTEL_CREATE";
    public static final String OP_HOUSE_CREATE = "HOUSE_CREATE";

    private final BookingIdempotencyRepository repository;

    public Optional<String> normalizeKey(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 100) {
            throw new BookingException("Idempotency key must be at most 100 characters", HttpStatus.BAD_REQUEST);
        }
        return Optional.of(trimmed);
    }

    /** Requires a non-blank client idempotency key for booking create. */
    public String requireKey(String raw) {
        return normalizeKey(raw).orElseThrow(() -> new BookingException(
                "Idempotency key is required",
                HttpStatus.BAD_REQUEST,
                "IDEMPOTENCY_KEY_REQUIRED"));
    }

    /**
     * When a prior successful create exists for this key, returns its booking id.
     * Throws CONFLICT when the key was used with a different request fingerprint.
     */
    @Transactional(readOnly = true)
    public Optional<UUID> findReplayBookingId(UUID userId, String operation, String key, String fingerprint) {
        return repository.findByUserIdAndOperationAndIdempotencyKey(userId, operation, key)
                .map(record -> {
                    if (!Objects.equals(record.getRequestFingerprint(), fingerprint)) {
                        throw new BookingException(
                                "Idempotency key was already used with a different booking request",
                                HttpStatus.CONFLICT,
                                "IDEMPOTENCY_KEY_MISMATCH");
                    }
                    return record.getBookingId();
                });
    }

    /**
     * Persists the mapping after a new booking is created. On concurrent races, reloads
     * the winner and validates fingerprint compatibility.
     */
    @Transactional
    public UUID recordOrReplay(
            UUID userId,
            String operation,
            String key,
            String fingerprint,
            PlatformEntityType entityType,
            UUID bookingId) {
        try {
            repository.saveAndFlush(BookingIdempotencyRecord.builder()
                    .userId(userId)
                    .operation(operation)
                    .idempotencyKey(key)
                    .entityType(entityType)
                    .bookingId(bookingId)
                    .requestFingerprint(fingerprint)
                    .build());
            return bookingId;
        } catch (DataIntegrityViolationException ex) {
            BookingIdempotencyRecord existing = repository
                    .findByUserIdAndOperationAndIdempotencyKey(userId, operation, key)
                    .orElseThrow(() -> ex);
            if (!Objects.equals(existing.getRequestFingerprint(), fingerprint)) {
                throw new BookingException(
                        "Idempotency key was already used with a different booking request",
                        HttpStatus.CONFLICT,
                        "IDEMPOTENCY_KEY_MISMATCH");
            }
            return existing.getBookingId();
        }
    }

    public static String fingerprint(Object... parts) {
        String canonical = Stream.of(parts)
                .map(BookingIdempotencyService::part)
                .collect(Collectors.joining("|"));
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static String part(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Iterable<?> iterable) {
            StringBuilder sb = new StringBuilder();
            for (Object item : iterable) {
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(part(item));
            }
            return sb.toString();
        }
        return String.valueOf(value).trim();
    }
}
