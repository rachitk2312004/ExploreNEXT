package com.explorenext.booking.repository;

import com.explorenext.booking.entity.PartnerDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PartnerDocumentRepository extends JpaRepository<PartnerDocument, UUID> {
    List<PartnerDocument> findByPartnerIdAndDeletedFalse(UUID partnerId);
}
