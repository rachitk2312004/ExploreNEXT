package com.explorenext.booking.platform.repository;

import com.explorenext.booking.platform.entity.ModerationHistory;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ModerationHistoryRepository extends JpaRepository<ModerationHistory, UUID> {
    Page<ModerationHistory> findByEntityTypeAndEntityIdAndDeletedFalseOrderByCreatedAtDesc(
            PlatformEntityType entityType, UUID entityId, Pageable pageable);
}
