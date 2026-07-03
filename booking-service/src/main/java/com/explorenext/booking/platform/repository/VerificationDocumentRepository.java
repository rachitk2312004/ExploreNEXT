package com.explorenext.booking.platform.repository;

import com.explorenext.booking.platform.entity.VerificationDocument;
import com.explorenext.booking.platform.enums.DocumentVerificationStatus;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VerificationDocumentRepository extends JpaRepository<VerificationDocument, UUID> {
    List<VerificationDocument> findByEntityTypeAndEntityIdAndDeletedFalseOrderByCreatedAtDesc(
            PlatformEntityType entityType, UUID entityId);

    Optional<VerificationDocument> findByIdAndDeletedFalse(UUID id);

    Page<VerificationDocument> findByStatusAndDeletedFalseOrderByCreatedAtDesc(
            DocumentVerificationStatus status, Pageable pageable);
}
