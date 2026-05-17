package com.explorenext.booking.repository;

import com.explorenext.booking.entity.ChatRoom;
import com.explorenext.booking.enums.ChatRoomType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatRoomRepository extends JpaRepository<ChatRoom, UUID> {
    Optional<ChatRoom> findByPartnerIdAndRoomTypeAndDeletedFalse(UUID partnerId, ChatRoomType roomType);
    List<ChatRoom> findByPartnerIdAndDeletedFalseOrderByLastMessageAtDesc(UUID partnerId);
}
