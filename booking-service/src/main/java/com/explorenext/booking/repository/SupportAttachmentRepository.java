package com.explorenext.booking.repository;

import com.explorenext.booking.entity.SupportAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SupportAttachmentRepository extends JpaRepository<SupportAttachment, UUID> {
    List<SupportAttachment> findByTicketIdAndDeletedFalse(UUID ticketId);
}
