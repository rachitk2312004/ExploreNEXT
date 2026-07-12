package com.explorenext.auth.notification.outbox;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.notification.NotificationIngestClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationOutboxRelayTest {

    @Mock NotificationOutboxRepository repository;
    @Mock NotificationIngestClient ingestClient;
    @Mock PlatformTransactionManager transactionManager;

    private AppProperties appProperties;
    private NotificationOutboxRelay relay;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getNotificationOutbox().setMaxAttempts(8);
        appProperties.getNotificationOutbox().setLeaseSeconds(60);
        appProperties.getNotificationOutbox().setWorkerId("test-worker");
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        relay = new NotificationOutboxRelay(repository, ingestClient, appProperties, transactionManager);
    }

    @Test
    void pendingBecomesSentOnSuccess() {
        NotificationOutboxEvent event = pendingEvent();
        when(repository.findReadyToSend(any(), any(), anyInt(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claim(eq(event.getId()), any(), any(), anyString(), anyInt())).thenReturn(1);
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));

        relay.pollAndRelay();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(event.getSentAt()).isNotNull();
        assertThat(event.getClaimedAt()).isNull();
        assertThat(event.getClaimOwner()).isNull();
        verify(repository).save(event);
    }

    @Test
    void failureMarksFailedWithBackoff() {
        NotificationOutboxEvent event = pendingEvent();
        when(repository.findReadyToSend(any(), any(), anyInt(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claim(eq(event.getId()), any(), any(), anyString(), anyInt())).thenReturn(1);
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));
        doThrow(new RuntimeException("down")).when(ingestClient).ingest(
                any(), any(), any(), any(), any(), any(), any(), any(), any());

        Instant before = Instant.now();
        relay.pollAndRelay();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThat(event.getNextAttemptAt()).isAfter(before.plusSeconds(1));
        assertThat(event.getClaimedAt()).isNull();
        assertThat(event.getClaimOwner()).isNull();
    }

    @Test
    void downtimeThenRecovery_secondCallSucceeds() {
        NotificationOutboxEvent event = pendingEvent();
        AtomicInteger calls = new AtomicInteger();

        when(repository.findReadyToSend(any(), any(), anyInt(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claim(eq(event.getId()), any(), any(), anyString(), anyInt())).thenReturn(1);
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));
        doAnswer(inv -> {
            if (calls.getAndIncrement() == 0) {
                throw new RuntimeException("temporary");
            }
            return null;
        }).when(ingestClient).ingest(any(), any(), any(), any(), any(), any(), any(), any(), any());

        relay.pollAndRelay();
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);

        event.setStatus(OutboxStatus.FAILED);
        event.setNextAttemptAt(Instant.now().minusSeconds(1));
        relay.pollAndRelay();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
        verify(ingestClient, times(2)).ingest(any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void concurrentWorkers_onlyOneClaims() {
        NotificationOutboxEvent event = pendingEvent();
        when(repository.findReadyToSend(any(), any(), anyInt(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claim(eq(event.getId()), any(), any(), anyString(), anyInt())).thenReturn(0);

        relay.pollAndRelay();

        verify(ingestClient, never()).ingest(any(), any(), any(), any(), any(), any(), any(), any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void expiredProcessingLease_isReclaimed() {
        NotificationOutboxEvent event = processingEvent(Instant.now().minusSeconds(120));
        when(repository.findReadyToSend(any(), any(), anyInt(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claim(eq(event.getId()), any(), any(), anyString(), anyInt())).thenReturn(1);
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));

        relay.pollAndRelay();

        verify(ingestClient).ingest(any(), any(), any(), any(), any(), any(), any(), any(), any());
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
    }

    @Test
    void activeProcessingLease_notReclaimed() {
        NotificationOutboxEvent event = processingEvent(Instant.now().minusSeconds(5));
        when(repository.findReadyToSend(any(), any(), anyInt(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claim(eq(event.getId()), any(), any(), anyString(), anyInt())).thenReturn(0);

        relay.pollAndRelay();

        verify(ingestClient, never()).ingest(any(), any(), any(), any(), any(), any(), any(), any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void duplicateDelivery_idempotent() {
        NotificationOutboxEvent event = processingEvent(Instant.now().minusSeconds(120));
        when(repository.findReadyToSend(any(), any(), anyInt(), any(Pageable.class))).thenReturn(List.of(event));
        when(repository.claim(eq(event.getId()), any(), any(), anyString(), anyInt())).thenReturn(1);
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));

        relay.pollAndRelay();
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);

        event.setStatus(OutboxStatus.PROCESSING);
        event.setClaimedAt(Instant.now().minusSeconds(120));
        event.setSentAt(null);
        relay.pollAndRelay();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
        verify(ingestClient, times(2)).ingest(any(), any(), any(), any(), any(), any(), any(), any(), any());
        verify(repository, times(2)).claim(eq(event.getId()), any(), any(), anyString(), anyInt());
    }

    private static NotificationOutboxEvent pendingEvent() {
        Instant now = Instant.now();
        return NotificationOutboxEvent.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .category("SUBSCRIPTION")
                .notificationType("SUBSCRIPTION_ACTIVE")
                .title("Title")
                .body("Body")
                .referenceId("sub")
                .idempotencyKey("auth:key:" + UUID.randomUUID())
                .sourceService("auth-service")
                .status(OutboxStatus.PENDING)
                .attempts(0)
                .nextAttemptAt(now)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    private static NotificationOutboxEvent processingEvent(Instant claimedAt) {
        NotificationOutboxEvent event = pendingEvent();
        event.setStatus(OutboxStatus.PROCESSING);
        event.setClaimedAt(claimedAt);
        event.setClaimOwner("crashed-worker");
        return event;
    }
}
