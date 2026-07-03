package com.explorenext.booking.websocket;

import com.explorenext.booking.dto.request.SendMessageRequest;
import com.explorenext.booking.dto.response.MessageResponse;
import com.explorenext.booking.dto.response.TypingIndicatorResponse;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.MessagingService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {
    private final MessagingService messagingService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat/{roomId}/send")
    @SendTo("/topic/chat/{roomId}")
    public MessageResponse send(@DestinationVariable UUID roomId, SendMessageRequest request) {
        return messagingService.sendMessage(roomId, request, SecurityUtils.currentUserId());
    }

    @MessageMapping("/chat/{roomId}/typing")
    public void typing(@DestinationVariable UUID roomId, boolean typing) {
        TypingIndicatorResponse indicator = TypingIndicatorResponse.builder()
                .userId(SecurityUtils.currentUserId())
                .roomId(roomId)
                .typing(typing)
                .build();
        messagingTemplate.convertAndSend("/topic/chat/" + roomId + "/typing", indicator);
    }
}
