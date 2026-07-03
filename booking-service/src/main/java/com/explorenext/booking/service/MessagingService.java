package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.SendMessageRequest;
import com.explorenext.booking.dto.response.ChatRoomResponse;
import com.explorenext.booking.dto.response.MessageResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.ChatRoom;
import com.explorenext.booking.entity.Message;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.ChatRoomType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.ChatRoomRepository;
import com.explorenext.booking.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MessagingService {
    private final ChatRoomRepository chatRoomRepository;
    private final MessageRepository messageRepository;
    private final PartnerService partnerService;
    private final BookingMapper mapper;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public ChatRoomResponse getOrCreatePartnerAdminRoom(UUID userId) {
        // Pending partners may use support chat (helps them resolve onboarding questions)
        Partner partner = partnerService.requirePartnerForInventory(userId);
        ChatRoom room = chatRoomRepository.findByPartnerIdAndRoomTypeAndDeletedFalse(partner.getId(), ChatRoomType.PARTNER_ADMIN)
                .orElseGet(() -> {
                    ChatRoom r = ChatRoom.builder()
                            .roomType(ChatRoomType.PARTNER_ADMIN)
                            .partner(partner)
                            .title("Partner Support - " + partner.getBusinessName())
                            .build();
                    return chatRoomRepository.save(r);
                });
        return toRoomResponse(room, userId);
    }

    public List<ChatRoomResponse> listRooms(UUID userId) {
        // Pending partners may list rooms (so they can track their support thread)
        Partner partner = partnerService.requirePartnerForInventory(userId);
        return chatRoomRepository.findByPartnerIdAndDeletedFalseOrderByLastMessageAtDesc(partner.getId())
                .stream()
                .map(r -> toRoomResponse(r, userId))
                .toList();
    }

    public PageResponse<MessageResponse> getMessages(UUID roomId, UUID userId, int page, int size) {
        ChatRoom room = requireRoomAccess(roomId, userId);
        var result = messageRepository.findByChatRoomIdAndDeletedFalseOrderByCreatedAtAsc(room.getId(),
                PageRequest.of(page, size, Sort.by("createdAt").ascending()));
        return PageResponse.from(result.map(mapper::toMessage));
    }

    @Transactional
    public MessageResponse sendMessage(UUID roomId, SendMessageRequest req, UUID userId) {
        ChatRoom room = requireRoomAccess(roomId, userId);
        Message message = Message.builder()
                .chatRoom(room)
                .senderId(userId)
                .content(req.getContent())
                .build();
        room.setLastMessageAt(Instant.now());
        room.getMessages().add(message);
        Message saved = messageRepository.save(message);
        chatRoomRepository.save(room);
        MessageResponse response = mapper.toMessage(saved);
        messagingTemplate.convertAndSend("/topic/chat/" + roomId, response);
        return response;
    }

    @Transactional
    public void markMessagesRead(UUID roomId, UUID userId) {
        ChatRoom room = requireRoomAccess(roomId, userId);
        messageRepository.findByChatRoomIdAndDeletedFalseOrderByCreatedAtAsc(room.getId(), PageRequest.of(0, 500))
                .forEach(m -> {
                    if (!m.getSenderId().equals(userId) && m.getReadAt() == null) {
                        m.setReadAt(Instant.now());
                        messageRepository.save(m);
                    }
                });
    }

    private ChatRoom requireRoomAccess(UUID roomId, UUID userId) {
        ChatRoom room = chatRoomRepository.findById(roomId)
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new BookingException("Chat room not found", HttpStatus.NOT_FOUND));
        if (com.explorenext.booking.security.SecurityUtils.hasRole("ADMIN")) {
            return room;
        }
        Partner partner = partnerService.requirePartnerForInventory(userId);
        if (room.getPartner() == null || !room.getPartner().getId().equals(partner.getId())) {
            throw new BookingException("Not authorized for this chat room", HttpStatus.FORBIDDEN);
        }
        return room;
    }

    private ChatRoomResponse toRoomResponse(ChatRoom room, UUID userId) {
        long unread = messageRepository.countByChatRoomIdAndReadAtIsNullAndDeletedFalseAndSenderIdNot(room.getId(), userId);
        String lastMessage = messageRepository.findFirstByChatRoomIdAndDeletedFalseOrderByCreatedAtDesc(room.getId())
                .map(Message::getContent)
                .orElse(null);
        return ChatRoomResponse.builder()
                .id(room.getId())
                .roomType(room.getRoomType())
                .partnerId(room.getPartner() != null ? room.getPartner().getId() : null)
                .title(room.getTitle())
                .lastMessageAt(room.getLastMessageAt())
                .lastMessage(lastMessage)
                .unreadCount(unread)
                .build();
    }
}
