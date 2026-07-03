package com.explorenext.booking.platform.service;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.platform.dto.ModerationHistoryResponse;
import com.explorenext.booking.platform.entity.ModerationHistory;
import com.explorenext.booking.platform.enums.ModerationAction;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.repository.ModerationHistoryRepository;
import com.explorenext.booking.platform.spi.OwnerResolverRegistry;
import com.explorenext.booking.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Reusable moderation audit trail. Any vertical calls {@link #record} on a status
 * transition; an audit row is written and the owning partner is notified.
 */
@Service
@RequiredArgsConstructor
public class ModerationAuditService {
    private final ModerationHistoryRepository repository;
    private final OwnerResolverRegistry ownerRegistry;
    private final NotificationService notificationService;

    @Transactional
    public ModerationHistory record(PlatformEntityType type, UUID entityId, String previousStatus,
                                    String newStatus, ModerationAction action, UUID performedBy, String note) {
        ModerationHistory history = repository.save(ModerationHistory.builder()
                .entityType(type)
                .entityId(entityId)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .action(action)
                .performedBy(performedBy)
                .note(note)
                .build());

        ownerRegistry.ownerUserId(type, entityId).ifPresent(ownerUserId ->
                notificationService.notify(ownerUserId, NotificationType.MODERATION_UPDATE,
                        "Listing " + action.name().toLowerCase(),
                        ownerRegistry.displayName(type, entityId) + " is now " + newStatus
                                + (note == null || note.isBlank() ? "." : ": " + note),
                        entityId));
        return history;
    }

    public PageResponse<ModerationHistoryResponse> history(PlatformEntityType type, UUID entityId, int page, int size) {
        return PageResponse.from(repository
                .findByEntityTypeAndEntityIdAndDeletedFalseOrderByCreatedAtDesc(type, entityId,
                        PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending()))
                .map(this::toResponse));
    }

    private ModerationHistoryResponse toResponse(ModerationHistory h) {
        return ModerationHistoryResponse.builder()
                .id(h.getId())
                .entityType(h.getEntityType())
                .entityId(h.getEntityId())
                .previousStatus(h.getPreviousStatus())
                .newStatus(h.getNewStatus())
                .action(h.getAction())
                .performedBy(h.getPerformedBy())
                .note(h.getNote())
                .createdAt(h.getCreatedAt())
                .build();
    }
}
