package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.ChatRoomType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class ChatRoomResponse {
    private UUID id;
    private ChatRoomType roomType;
    private UUID partnerId;
    private String title;
    private Instant lastMessageAt;
    private String lastMessage;
    private long unreadCount;
}
