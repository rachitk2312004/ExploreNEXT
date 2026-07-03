package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.SendMessageRequest;
import com.explorenext.booking.dto.response.ChatRoomResponse;
import com.explorenext.booking.dto.response.MessageResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.Partner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerChatService {
    private final MessagingService messagingService;

    public List<ChatRoomResponse> listChats(UUID userId) {
        return messagingService.listRooms(userId);
    }

    @Transactional
    public ChatRoomResponse getOrCreateAdminChat(UUID userId) {
        return messagingService.getOrCreatePartnerAdminRoom(userId);
    }

    public PageResponse<MessageResponse> getMessages(UUID roomId, UUID userId, int page, int limit) {
        int size = Math.min(Math.max(limit, 1), 100);
        return messagingService.getMessages(roomId, userId, page, size);
    }

    @Transactional
    public MessageResponse sendMessage(UUID roomId, SendMessageRequest req, UUID userId) {
        return messagingService.sendMessage(roomId, req, userId);
    }

    @Transactional
    public void markRead(UUID roomId, UUID userId) {
        messagingService.markMessagesRead(roomId, userId);
    }
}
