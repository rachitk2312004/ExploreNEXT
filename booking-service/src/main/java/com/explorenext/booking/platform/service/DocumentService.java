package com.explorenext.booking.platform.service;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.dto.DocumentResponse;
import com.explorenext.booking.platform.entity.VerificationDocument;
import com.explorenext.booking.platform.enums.DocumentCategory;
import com.explorenext.booking.platform.enums.DocumentVerificationStatus;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.repository.VerificationDocumentRepository;
import com.explorenext.booking.platform.spi.OwnerResolverRegistry;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Reusable verification-document module: owners upload/replace/delete documents
 * for any listing; admins approve/reject. Owner notified on review decisions.
 */
@Service
@RequiredArgsConstructor
public class DocumentService {
    private final VerificationDocumentRepository repository;
    private final CloudinaryStorageService storage;
    private final OwnerResolverRegistry ownerRegistry;
    private final NotificationService notificationService;

    @Transactional
    public DocumentResponse upload(PlatformEntityType type, UUID entityId, DocumentCategory category,
                                   MultipartFile file, UUID userId) {
        requireOwnerOrAdmin(type, entityId, userId);
        CloudinaryStorageService.Stored stored = storage.upload(file, folder(type, entityId));
        VerificationDocument doc = VerificationDocument.builder()
                .entityType(type)
                .entityId(entityId)
                .category(category)
                .fileUrl(stored.url())
                .publicId(stored.publicId())
                .fileName(file.getOriginalFilename())
                .status(DocumentVerificationStatus.PENDING)
                .uploadedBy(userId)
                .build();
        return toResponse(repository.save(doc));
    }

    @Transactional
    public DocumentResponse replace(UUID documentId, MultipartFile file, UUID userId) {
        VerificationDocument doc = require(documentId);
        requireOwnerOrAdmin(doc.getEntityType(), doc.getEntityId(), userId);
        String oldPublicId = doc.getPublicId();
        CloudinaryStorageService.Stored stored = storage.upload(file, folder(doc.getEntityType(), doc.getEntityId()));
        doc.setFileUrl(stored.url());
        doc.setPublicId(stored.publicId());
        doc.setFileName(file.getOriginalFilename());
        doc.setStatus(DocumentVerificationStatus.PENDING);
        doc.setAdminNote(null);
        doc.setReviewedBy(null);
        doc.setReviewedAt(null);
        DocumentResponse resp = toResponse(repository.save(doc));
        storage.delete(oldPublicId);
        return resp;
    }

    @Transactional
    public void delete(UUID documentId, UUID userId) {
        VerificationDocument doc = require(documentId);
        requireOwnerOrAdmin(doc.getEntityType(), doc.getEntityId(), userId);
        doc.setDeleted(true);
        doc.setDeletedAt(Instant.now());
        repository.save(doc);
        storage.delete(doc.getPublicId());
    }

    public List<DocumentResponse> list(PlatformEntityType type, UUID entityId, UUID userId) {
        requireOwnerOrAdmin(type, entityId, userId);
        return repository.findByEntityTypeAndEntityIdAndDeletedFalseOrderByCreatedAtDesc(type, entityId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public PageResponse<DocumentResponse> adminQueue(DocumentVerificationStatus status, int page, int size) {
        DocumentVerificationStatus s = status == null ? DocumentVerificationStatus.PENDING : status;
        return PageResponse.from(repository
                .findByStatusAndDeletedFalseOrderByCreatedAtDesc(s, PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    @Transactional
    public DocumentResponse approve(UUID documentId, UUID adminId, String note) {
        return review(documentId, adminId, note, DocumentVerificationStatus.APPROVED,
                NotificationType.DOCUMENT_APPROVED, "Document approved");
    }

    @Transactional
    public DocumentResponse reject(UUID documentId, UUID adminId, String note) {
        return review(documentId, adminId, note, DocumentVerificationStatus.REJECTED,
                NotificationType.DOCUMENT_REJECTED, "Document rejected");
    }

    private DocumentResponse review(UUID documentId, UUID adminId, String note,
                                    DocumentVerificationStatus status, NotificationType notif, String title) {
        VerificationDocument doc = require(documentId);
        doc.setStatus(status);
        doc.setAdminNote(note);
        doc.setReviewedBy(adminId);
        doc.setReviewedAt(Instant.now());
        DocumentResponse resp = toResponse(repository.save(doc));
        ownerRegistry.ownerUserId(doc.getEntityType(), doc.getEntityId()).ifPresent(ownerUserId ->
                notificationService.notify(ownerUserId, notif, title,
                        doc.getCategory() + " document was " + status.name().toLowerCase()
                                + (note == null || note.isBlank() ? "." : ": " + note),
                        doc.getEntityId()));
        return resp;
    }

    private void requireOwnerOrAdmin(PlatformEntityType type, UUID entityId, UUID userId) {
        if (SecurityUtils.hasRole("ADMIN")) {
            return;
        }
        boolean owner = ownerRegistry.ownerUserId(type, entityId).map(uid -> uid.equals(userId)).orElse(false);
        if (!owner) {
            throw new BookingException("You do not own this listing", HttpStatus.FORBIDDEN);
        }
    }

    private VerificationDocument require(UUID documentId) {
        return repository.findByIdAndDeletedFalse(documentId)
                .orElseThrow(() -> new BookingException("Document not found", HttpStatus.NOT_FOUND));
    }

    private String folder(PlatformEntityType type, UUID entityId) {
        return "explorenext/documents/" + type.name().toLowerCase() + "/" + entityId;
    }

    private DocumentResponse toResponse(VerificationDocument d) {
        return DocumentResponse.builder()
                .id(d.getId())
                .entityType(d.getEntityType())
                .entityId(d.getEntityId())
                .category(d.getCategory())
                .fileUrl(d.getFileUrl())
                .fileName(d.getFileName())
                .status(d.getStatus())
                .adminNote(d.getAdminNote())
                .uploadedBy(d.getUploadedBy())
                .reviewedBy(d.getReviewedBy())
                .reviewedAt(d.getReviewedAt())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .build();
    }
}
