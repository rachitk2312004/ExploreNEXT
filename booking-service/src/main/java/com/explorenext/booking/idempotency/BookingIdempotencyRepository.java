package com.explorenext.booking.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BookingIdempotencyRepository extends JpaRepository<BookingIdempotencyRecord, UUID> {

    Optional<BookingIdempotencyRecord> findByUserIdAndOperationAndIdempotencyKey(
            UUID userId, String operation, String idempotencyKey);
}
