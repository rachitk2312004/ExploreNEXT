package com.explorenext.booking.websocket;

import com.explorenext.booking.dto.request.SendMessageRequest;
import com.explorenext.booking.dto.response.MessageResponse;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.MessagingService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {
    private final MessagingService messagingService;

    @MessageMapping("/chat/{roomId}/send")
    @SendTo("/topic/chat/{roomId}")
    public MessageResponse send(@DestinationVariable UUID roomId, SendMessageRequest request) {
        return messagingService.sendMessage(roomId, request, SecurityUtils.currentUserId());
    }
}
