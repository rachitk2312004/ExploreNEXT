package com.explorenext.booking.notification.outbox;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.notification.NotificationIngestClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Relays pending notification outbox rows to notification-service.
 * <p>
 * Claims use a time-bounded lease ({@code app.notification-outbox.lease-seconds}, default 60s).
 * While ingest is in flight the owning worker renews {@code claimed_at} so active delivery is not
 * reclaimed. After a crash (no renewals) another worker may reclaim once the lease expires.
 */
@Slf4j
@Component
public class NotificationOutboxRelay {

    private static final int DEFAULT_BATCH_SIZE = 50;

    private final NotificationOutboxRepository repository;
    private final NotificationIngestClient ingestClient;
    private final AppProperties appProperties;
    private final TransactionTemplate transactionTemplate;
    private final String workerId;

    public NotificationOutboxRelay(
            NotificationOutboxRepository repository,
            NotificationIngestClient ingestClient,
            AppProperties appProperties,
            PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.ingestClient = ingestClient;
        this.appProperties = appProperties;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.workerId = resolveWorkerId(appProperties.getNotificationOutbox().getWorkerId());
    }

    @Scheduled(fixedDelayString = "${app.notification-outbox.poll-ms:5000}")
    public void pollAndRelay() {
        Instant now = Instant.now();
        int maxAttempts = appProperties.getNotificationOutbox().getMaxAttempts();
        Instant leaseExpiredBefore = now.minusSeconds(
                appProperties.getNotificationOutbox().getLeaseSeconds());
        List<NotificationOutboxEvent> batch = repository.findReadyToSend(
                now, leaseExpiredBefore, maxAttempts, PageRequest.of(0, DEFAULT_BATCH_SIZE));

        for (NotificationOutboxEvent candidate : batch) {
            Instant claimNow = Instant.now();
            Instant claimLeaseExpiredBefore = claimNow.minusSeconds(
                    appProperties.getNotificationOutbox().getLeaseSeconds());
            Boolean claimed = transactionTemplate.execute(status ->
                    repository.claim(
                            candidate.getId(),
                            claimNow,
                            claimLeaseExpiredBefore,
                            workerId,
                            maxAttempts) == 1);
            if (!Boolean.TRUE.equals(claimed)) {
                continue;
            }

            try {
                deliverWithLeaseHeartbeat(candidate);
                markSent(candidate.getId());
            } catch (Exception ex) {
                log.warn("Outbox relay failed id={} type={} key={}: {}",
                        candidate.getId(), candidate.getNotificationType(),
                        candidate.getIdempotencyKey(), ex.getMessage());
                markFailed(candidate.getId(), ex.getMessage(), maxAttempts);
            }
        }
    }

    /**
     * Runs ingest while periodically renewing the PROCESSING lease for this worker.
     */
    void deliverWithLeaseHeartbeat(NotificationOutboxEvent candidate) {
        long leaseSeconds = Math.max(1L, appProperties.getNotificationOutbox().getLeaseSeconds());
        long renewEveryMs = Math.max(1_000L, (leaseSeconds * 1000L) / 3);
        ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "outbox-lease-" + candidate.getId());
            t.setDaemon(true);
            return t;
        });
        ScheduledFuture<?> future = heartbeat.scheduleAtFixedRate(
                () -> renewLeaseQuietly(candidate.getId()),
                renewEveryMs,
                renewEveryMs,
                TimeUnit.MILLISECONDS);
        try {
            renewLeaseQuietly(candidate.getId());
            ingestClient.ingest(
                    candidate.getUserId(),
                    candidate.getCategory(),
                    candidate.getNotificationType(),
                    candidate.getTitle(),
                    candidate.getBody(),
                    candidate.getReferenceId(),
                    candidate.getDeepLink(),
                    candidate.getIdempotencyKey(),
                    candidate.getSourceService());
        } finally {
            future.cancel(false);
            heartbeat.shutdownNow();
        }
    }

    private void renewLeaseQuietly(UUID id) {
        try {
            transactionTemplate.executeWithoutResult(status ->
                    repository.renewLease(id, Instant.now(), workerId));
        } catch (Exception ex) {
            log.debug("Outbox lease renew failed id={}: {}", id, ex.getMessage());
        }
    }

    @Scheduled(cron = "0 30 3 * * *")
    public void cleanupSent() {
        int retentionDays = appProperties.getNotificationOutbox().getRetentionDays();
        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        Integer deleted = transactionTemplate.execute(status -> repository.deleteSentBefore(cutoff));
        if (deleted != null && deleted > 0) {
            log.info("Deleted {} sent notification outbox rows older than {} days", deleted, retentionDays);
        }
    }

    private void markSent(java.util.UUID id) {
        transactionTemplate.executeWithoutResult(status -> repository.findById(id).ifPresent(event -> {
            Instant now = Instant.now();
            event.setStatus(OutboxStatus.SENT);
            event.setSentAt(now);
            event.setUpdatedAt(now);
            event.setLastError(null);
            event.setClaimedAt(null);
            event.setClaimOwner(null);
            repository.save(event);
        }));
    }

    private void markFailed(java.util.UUID id, String error, int maxAttempts) {
        transactionTemplate.executeWithoutResult(status -> repository.findById(id).ifPresent(event -> {
            Instant now = Instant.now();
            int attempts = event.getAttempts() + 1;
            event.setAttempts(attempts);
            event.setStatus(OutboxStatus.FAILED);
            event.setLastError(truncate(error));
            event.setUpdatedAt(now);
            event.setClaimedAt(null);
            event.setClaimOwner(null);
            if (attempts < maxAttempts) {
                long backoffSeconds = Math.min(300L, (long) Math.pow(2, attempts));
                event.setNextAttemptAt(now.plus(Duration.ofSeconds(backoffSeconds)));
            } else {
                event.setNextAttemptAt(now.plus(365, ChronoUnit.DAYS));
            }
            repository.save(event);
        }));
    }

    static String resolveWorkerId(String configured) {
        if (configured != null && !configured.isBlank()) {
            return configured.trim();
        }
        try {
            String host = InetAddress.getLocalHost().getHostName();
            return host + "-" + UUID.randomUUID().toString().substring(0, 8);
        } catch (Exception ignored) {
            return UUID.randomUUID().toString();
        }
    }

    private static String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() <= 2000 ? message : message.substring(0, 2000);
    }
}
