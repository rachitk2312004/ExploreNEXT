package com.explorenext.social.notification.outbox;

import com.explorenext.social.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Polls the notification outbox, delivers via HTTP ingest, and cleans up old SENT rows.
 * <p>
 * Claims use a time-bounded lease ({@code app.notification-outbox.lease-seconds}, default 60s).
 * While ingest is in flight the owning worker renews {@code claimed_at} so active delivery is not
 * reclaimed. After a crash (no renewals) another worker may reclaim once the lease expires.
 */
@Slf4j
@Component
public class OutboxRelay {

    private final NotificationOutboxRepository repository;
    private final NotificationIngestClient ingestClient;
    private final AppProperties appProperties;
    private final TransactionTemplate transactionTemplate;
    private final String workerId;

    public OutboxRelay(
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
        int maxAttempts = appProperties.getNotificationOutbox().getMaxAttempts();
        int batchSize = appProperties.getNotificationOutbox().getBatchSize();
        Instant now = Instant.now();
        Instant leaseExpiredBefore = now.minusSeconds(
                appProperties.getNotificationOutbox().getLeaseSeconds());
        List<NotificationOutboxEvent> batch = repository.findReadyToSend(
                now, leaseExpiredBefore, maxAttempts, PageRequest.of(0, batchSize));
        for (NotificationOutboxEvent event : batch) {
            processOne(event.getId());
        }
    }

    public void processOne(UUID id) {
        Instant now = Instant.now();
        int maxAttempts = appProperties.getNotificationOutbox().getMaxAttempts();
        Instant leaseExpiredBefore = now.minusSeconds(
                appProperties.getNotificationOutbox().getLeaseSeconds());
        Boolean claimed = transactionTemplate.execute(status ->
                repository.claim(id, now, leaseExpiredBefore, workerId, maxAttempts) == 1);
        if (!Boolean.TRUE.equals(claimed)) {
            return;
        }
        NotificationOutboxEvent event = repository.findById(id).orElse(null);
        if (event == null) {
            return;
        }
        try {
            deliverWithLeaseHeartbeat(event);
            transactionTemplate.executeWithoutResult(status -> repository.findById(id).ifPresent(e -> {
                e.setStatus(OutboxStatus.SENT);
                e.setSentAt(Instant.now());
                e.setLastError(null);
                e.setClaimedAt(null);
                e.setClaimOwner(null);
                repository.save(e);
            }));
        } catch (Exception ex) {
            transactionTemplate.executeWithoutResult(status -> repository.findById(id).ifPresent(e -> {
                int attempts = e.getAttempts() + 1;
                e.setAttempts(attempts);
                e.setStatus(OutboxStatus.FAILED);
                e.setLastError(truncate(ex.getMessage()));
                e.setClaimedAt(null);
                e.setClaimOwner(null);
                long delaySeconds = Math.min(300L, (long) Math.pow(2, attempts));
                e.setNextAttemptAt(Instant.now().plus(Duration.ofSeconds(delaySeconds)));
                repository.save(e);
            }));
            log.warn("notification_outbox_relay_failed id={} error={}",
                    id, ex.getMessage());
        }
    }

    void deliverWithLeaseHeartbeat(NotificationOutboxEvent event) {
        long leaseSeconds = Math.max(1L, appProperties.getNotificationOutbox().getLeaseSeconds());
        long renewEveryMs = Math.max(1_000L, (leaseSeconds * 1000L) / 3);
        ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "outbox-lease-" + event.getId());
            t.setDaemon(true);
            return t;
        });
        ScheduledFuture<?> future = heartbeat.scheduleAtFixedRate(
                () -> renewLeaseQuietly(event.getId()),
                renewEveryMs,
                renewEveryMs,
                TimeUnit.MILLISECONDS);
        try {
            renewLeaseQuietly(event.getId());
            ingestClient.ingest(
                    event.getUserId(),
                    event.getCategory(),
                    event.getNotificationType(),
                    event.getTitle(),
                    event.getBody(),
                    event.getReferenceId(),
                    event.getDeepLink(),
                    event.getIdempotencyKey(),
                    event.getSourceService());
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
        transactionTemplate.executeWithoutResult(status -> {
            Instant before = Instant.now().minus(Duration.ofDays(7));
            int deleted = repository.deleteSentBefore(before);
            if (deleted > 0) {
                log.info("notification_outbox_cleanup deleted={}", deleted);
            }
        });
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
