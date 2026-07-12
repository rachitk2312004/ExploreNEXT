package com.explorenext.booking.notification.outbox;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(NotificationOutboxService.class)
@ActiveProfiles("test")
class NotificationOutboxServiceTest {

    @Autowired
    private NotificationOutboxService outboxService;

    @Autowired
    private NotificationOutboxRepository repository;

    @Test
    void enqueue_persistsPendingEvent() {
        UUID userId = UUID.randomUUID();
        String key = "booking:TEST:" + userId + ":ref1";

        NotificationOutboxEvent saved = outboxService.enqueue(
                userId, "BOOKING", "NEW_BOOKING", "Title", "Body",
                "ref1", null, key, "booking-service");

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(saved.getAttempts()).isZero();
        assertThat(repository.findByIdempotencyKey(key)).isPresent();
    }

    @Test
    void enqueue_duplicateIdempotencyKey_returnsExisting() {
        UUID userId = UUID.randomUUID();
        String key = "booking:DUP:" + userId;

        NotificationOutboxEvent first = outboxService.enqueue(
                userId, "BOOKING", "NEW_BOOKING", "A", "B",
                null, null, key, "booking-service");
        NotificationOutboxEvent second = outboxService.enqueue(
                userId, "BOOKING", "NEW_BOOKING", "A2", "B2",
                null, null, key, "booking-service");

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void cleanup_deletesOldSentRows() {
        Instant now = Instant.now();
        NotificationOutboxEvent old = NotificationOutboxEvent.builder()
                .userId(UUID.randomUUID())
                .category("BOOKING")
                .notificationType("NEW_BOOKING")
                .title("old")
                .idempotencyKey("booking:old:" + UUID.randomUUID())
                .sourceService("booking-service")
                .status(OutboxStatus.SENT)
                .attempts(1)
                .nextAttemptAt(now)
                .createdAt(now.minusSeconds(86400 * 10))
                .updatedAt(now.minusSeconds(86400 * 10))
                .sentAt(now.minusSeconds(86400 * 10))
                .build();
        NotificationOutboxEvent recent = NotificationOutboxEvent.builder()
                .userId(UUID.randomUUID())
                .category("BOOKING")
                .notificationType("NEW_BOOKING")
                .title("recent")
                .idempotencyKey("booking:recent:" + UUID.randomUUID())
                .sourceService("booking-service")
                .status(OutboxStatus.SENT)
                .attempts(1)
                .nextAttemptAt(now)
                .createdAt(now)
                .updatedAt(now)
                .sentAt(now)
                .build();
        repository.save(old);
        repository.save(recent);

        int deleted = repository.deleteSentBefore(now.minusSeconds(86400 * 7));
        assertThat(deleted).isEqualTo(1);
        assertThat(repository.count()).isEqualTo(1);
    }
}
