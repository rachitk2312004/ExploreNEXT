package com.explorenext.booking.repository;

import com.explorenext.booking.entity.SupportTicket;
import com.explorenext.booking.enums.SupportTicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, UUID> {
    Page<SupportTicket> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId, Pageable pageable);

    Page<SupportTicket> findByPartnerIdAndStatusAndDeletedFalseOrderByCreatedAtDesc(
            UUID partnerId, SupportTicketStatus status, Pageable pageable);

    Optional<SupportTicket> findByIdAndPartnerIdAndDeletedFalse(UUID id, UUID partnerId);
}
