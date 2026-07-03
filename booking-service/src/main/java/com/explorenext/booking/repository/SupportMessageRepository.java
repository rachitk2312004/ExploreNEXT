package com.explorenext.booking.repository;

import com.explorenext.booking.entity.SupportMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SupportMessageRepository extends JpaRepository<SupportMessage, UUID> {
    List<SupportMessage> findByTicketIdAndDeletedFalseOrderByCreatedAtAsc(UUID ticketId);
}
