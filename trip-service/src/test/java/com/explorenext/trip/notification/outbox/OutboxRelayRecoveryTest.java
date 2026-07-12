package com.explorenext.trip.notification.outbox;

import com.explorenext.trip.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxRelayRecoveryTest {

    @Mock
    private NotificationOutboxRepository repository;
    @Mock
    private NotificationIngestClient ingestClient;
    @Mock
    private PlatformTransactionManager transactionManager;

    private OutboxRelay relay;
    private UUID eventId;
    private NotificationOutboxEvent event;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getNotificationOutbox().setMaxAttempts(8);
        props.getNotificationOutbox().setLeaseSeconds(60);
        props.getNotificationOutbox().setWorkerId("test-worker");
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        relay = new OutboxRelay(repository, ingestClient, props, transactionManager);

        eventId = UUID.randomUUID();
        event = NotificationOutboxEvent.builder()
                .id(eventId)
                .userId(UUID.randomUUID())
                .category("TRIP")
                .notificationType("TRIP_UPCOMING")
                .title("Trip coming up")
                .body("starts tomorrow")
                .referenceId(UUID.randomUUID().toString())
                .idempotencyKey("trip:reminder:test")
                .sourceService("trip-service")
                .status(OutboxStatus.PENDING)
                .attempts(0)
                .nextAttemptAt(Instant.now())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @Test
    void recoverAfterTransientFailure_marksSentOnRetry() {
        when(repository.claim(eq(eventId), any(), any(), anyString(), anyInt())).thenReturn(1);
        when(repository.findById(eventId)).thenReturn(Optional.of(event));
        when(repository.renewLease(eq(eventId), any(), eq("test-worker"))).thenReturn(1);
        doThrow(new RuntimeException("notification-service down"))
                .doNothing()
                .when(ingestClient).ingest(
                        any(), any(), any(), any(), any(), any(), any(), any(), any());

        relay.processOne(eventId);

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThat(event.getNextAttemptAt()).isAfter(Instant.now().minusSeconds(1));
        assertThat(event.getClaimedAt()).isNull();
        assertThat(event.getClaimOwner()).isNull();
        verify(repository, atLeastOnce()).save(event);

        event.setStatus(OutboxStatus.FAILED);
        relay.processOne(eventId);

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(event.getSentAt()).isNotNull();
        assertThat(event.getLastError()).isNull();
        verify(ingestClient, times(2)).ingest(
                any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void claimMiss_skipsIngest() {
        when(repository.claim(eq(eventId), any(), any(), anyString(), anyInt())).thenReturn(0);

        relay.processOne(eventId);

        verifyNoInteractions(ingestClient);
        verify(repository, never()).save(any());
    }

    @Test
    void expiredProcessingLease_isReclaimed() {
        event.setStatus(OutboxStatus.PROCESSING);
        event.setClaimedAt(Instant.now().minusSeconds(120));
        event.setClaimOwner("crashed-worker");
        when(repository.claim(eq(eventId), any(), any(), anyString(), anyInt())).thenReturn(1);
        when(repository.findById(eventId)).thenReturn(Optional.of(event));
        when(repository.renewLease(eq(eventId), any(), eq("test-worker"))).thenReturn(1);

        relay.processOne(eventId);

        verify(ingestClient).ingest(any(), any(), any(), any(), any(), any(), any(), any(), any());
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(event.getClaimedAt()).isNull();
    }

    @Test
    void activeProcessingLease_notReclaimed() {
        event.setStatus(OutboxStatus.PROCESSING);
        event.setClaimedAt(Instant.now().minusSeconds(5));
        event.setClaimOwner("other-worker");
        when(repository.claim(eq(eventId), any(), any(), anyString(), anyInt())).thenReturn(0);

        relay.processOne(eventId);

        verifyNoInteractions(ingestClient);
        verify(repository, never()).save(any());
    }

    @Test
    void concurrentWorkers_onlyOneClaims() {
        when(repository.claim(eq(eventId), any(), any(), anyString(), anyInt())).thenReturn(0);

        relay.processOne(eventId);

        verifyNoInteractions(ingestClient);
        verify(repository, never()).save(any());
    }

    @Test
    void duplicateDelivery_idempotent() {
        event.setStatus(OutboxStatus.PROCESSING);
        event.setClaimedAt(Instant.now().minusSeconds(120));
        when(repository.claim(eq(eventId), any(), any(), anyString(), anyInt())).thenReturn(1);
        when(repository.findById(eventId)).thenReturn(Optional.of(event));
        when(repository.renewLease(eq(eventId), any(), eq("test-worker"))).thenReturn(1);

        relay.processOne(eventId);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);

        event.setStatus(OutboxStatus.PROCESSING);
        event.setClaimedAt(Instant.now().minusSeconds(120));
        event.setSentAt(null);
        relay.processOne(eventId);

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
        verify(ingestClient, times(2)).ingest(any(), any(), any(), any(), any(), any(), any(), any(), any());
        verify(repository, times(2)).claim(eq(eventId), any(), any(), anyString(), anyInt());
    }

    @Test
    void longRunningDelivery_renewsLease() throws Exception {
        AppProperties props = new AppProperties();
        props.getNotificationOutbox().setMaxAttempts(8);
        props.getNotificationOutbox().setLeaseSeconds(3);
        props.getNotificationOutbox().setWorkerId("test-worker");
        OutboxRelay shortLeaseRelay = new OutboxRelay(repository, ingestClient, props, transactionManager);

        when(repository.claim(eq(eventId), any(), any(), anyString(), anyInt())).thenReturn(1);
        when(repository.findById(eventId)).thenReturn(Optional.of(event));
        when(repository.renewLease(eq(eventId), any(), eq("test-worker"))).thenReturn(1);
        doAnswer(inv -> {
            Thread.sleep(1_200);
            return null;
        }).when(ingestClient).ingest(any(), any(), any(), any(), any(), any(), any(), any(), any());

        shortLeaseRelay.processOne(eventId);

        verify(repository, atLeast(2)).renewLease(eq(eventId), any(), eq("test-worker"));
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
    }
}
