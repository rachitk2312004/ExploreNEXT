package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    Page<Message> findByChatRoomIdAndDeletedFalseOrderByCreatedAtAsc(UUID chatRoomId, Pageable pageable);
    long countByChatRoomIdAndReadAtIsNullAndDeletedFalseAndSenderIdNot(UUID chatRoomId, UUID senderId);

    java.util.Optional<Message> findFirstByChatRoomIdAndDeletedFalseOrderByCreatedAtDesc(UUID chatRoomId);
}
