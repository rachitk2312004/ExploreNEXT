package com.explorenext.auth.notification.outbox;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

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
        String key = "auth:subscription:" + userId + ":ACTIVE:1";

        NotificationOutboxEvent saved = outboxService.enqueue(
                userId, "SUBSCRIPTION", "SUBSCRIPTION_ACTIVE", "Title", "Body",
                userId.toString(), null, key, "auth-service");

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(repository.findByIdempotencyKey(key)).isPresent();
    }

    @Test
    void enqueue_duplicateIdempotencyKey_returnsExisting() {
        UUID userId = UUID.randomUUID();
        String key = "auth:dup:" + userId;

        NotificationOutboxEvent first = outboxService.enqueue(
                userId, "SUBSCRIPTION", "SUBSCRIPTION_ACTIVE", "A", "B",
                null, null, key, "auth-service");
        NotificationOutboxEvent second = outboxService.enqueue(
                userId, "SUBSCRIPTION", "SUBSCRIPTION_ACTIVE", "A2", "B2",
                null, null, key, "auth-service");

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(repository.count()).isEqualTo(1);
    }
}
