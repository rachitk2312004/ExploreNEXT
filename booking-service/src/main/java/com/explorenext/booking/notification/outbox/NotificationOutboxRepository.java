package com.explorenext.booking.notification.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutboxEvent, UUID> {

    Optional<NotificationOutboxEvent> findByIdempotencyKey(String idempotencyKey);

    @Query("""
            SELECT e FROM NotificationOutboxEvent e
            WHERE (
                (e.status IN (com.explorenext.booking.notification.outbox.OutboxStatus.PENDING,
                              com.explorenext.booking.notification.outbox.OutboxStatus.FAILED)
                 AND e.nextAttemptAt <= :now)
                OR (e.status = com.explorenext.booking.notification.outbox.OutboxStatus.PROCESSING
                    AND e.claimedAt < :leaseExpiredBefore)
            )
              AND e.attempts < :maxAttempts
            ORDER BY e.createdAt ASC
            """)
    List<NotificationOutboxEvent> findReadyToSend(
            @Param("now") Instant now,
            @Param("leaseExpiredBefore") Instant leaseExpiredBefore,
            @Param("maxAttempts") int maxAttempts,
            Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE NotificationOutboxEvent e
            SET e.status = com.explorenext.booking.notification.outbox.OutboxStatus.PROCESSING,
                e.claimedAt = :now,
                e.claimOwner = :owner,
                e.updatedAt = :now
            WHERE e.id = :id
              AND (
                e.status IN (com.explorenext.booking.notification.outbox.OutboxStatus.PENDING,
                             com.explorenext.booking.notification.outbox.OutboxStatus.FAILED)
                OR (e.status = com.explorenext.booking.notification.outbox.OutboxStatus.PROCESSING
                    AND e.claimedAt < :leaseExpiredBefore)
              )
              AND e.attempts < :maxAttempts
            """)
    int claim(
            @Param("id") UUID id,
            @Param("now") Instant now,
            @Param("leaseExpiredBefore") Instant leaseExpiredBefore,
            @Param("owner") String owner,
            @Param("maxAttempts") int maxAttempts);

    /**
     * Extends the exclusive lease for the owning worker so long-running ingest is not reclaimed.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE NotificationOutboxEvent e
            SET e.claimedAt = :now,
                e.updatedAt = :now
            WHERE e.id = :id
              AND e.status = com.explorenext.booking.notification.outbox.OutboxStatus.PROCESSING
              AND e.claimOwner = :owner
            """)
    int renewLease(
            @Param("id") UUID id,
            @Param("now") Instant now,
            @Param("owner") String owner);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            DELETE FROM NotificationOutboxEvent e
            WHERE e.status = com.explorenext.booking.notification.outbox.OutboxStatus.SENT
              AND e.sentAt < :before
            """)
    int deleteSentBefore(@Param("before") Instant before);
}
