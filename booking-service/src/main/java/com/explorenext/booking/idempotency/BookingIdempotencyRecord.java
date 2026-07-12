package com.explorenext.booking.idempotency;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Maps a client idempotency key to the booking created for that attempt.
 * Unique per (userId, operation, idempotencyKey).
 */
@Entity
@Table(name = "booking_idempotency", uniqueConstraints = {
        @UniqueConstraint(name = "uq_booking_idempotency_user_op_key",
                columnNames = {"user_id", "operation", "idempotency_key"})
})
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingIdempotencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 64)
    private String operation;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 32)
    private PlatformEntityType entityType;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "request_fingerprint", nullable = false, length = 64)
    private String requestFingerprint;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
