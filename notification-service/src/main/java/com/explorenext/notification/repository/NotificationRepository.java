package com.explorenext.notification.repository;

import com.explorenext.notification.entity.Notification;
import com.explorenext.notification.enums.DeliveryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    Optional<Notification> findByIdempotencyKey(String idempotencyKey);

    Optional<Notification> findByIdAndDeletedFalse(UUID id);

    Page<Notification> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    long countByUserIdAndReadFalseAndDeletedFalse(UUID userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Notification n
            SET n.read = true, n.readAt = :readAt, n.updatedAt = :readAt
            WHERE n.userId = :userId AND n.read = false AND n.deleted = false
            """)
    int markAllRead(@Param("userId") UUID userId, @Param("readAt") Instant readAt);

    @Query("""
            SELECT n FROM Notification n
            WHERE n.deleted = false
              AND n.deliveryStatus = :status
              AND n.pushAttempts < :maxAttempts
            ORDER BY n.createdAt ASC
            """)
    List<Notification> findPendingForPush(@Param("status") DeliveryStatus status,
                                          @Param("maxAttempts") int maxAttempts,
                                          Pageable pageable);
}
