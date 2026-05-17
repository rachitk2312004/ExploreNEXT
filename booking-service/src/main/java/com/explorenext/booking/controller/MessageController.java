package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.SendMessageRequest;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.ChatRoomResponse;
import com.explorenext.booking.dto.response.MessageResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.MessagingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
@Tag(name = "Messages")
public class MessageController {
    private final MessagingService messagingService;

    @GetMapping("/rooms")
    public ResponseEntity<ApiResponse<List<ChatRoomResponse>>> rooms() {
        return ResponseEntity.ok(ApiResponse.success("Chat rooms",
                messagingService.listRooms(SecurityUtils.currentUserId())));
    }

    @PostMapping("/rooms/partner-admin")
    public ResponseEntity<ApiResponse<ChatRoomResponse>> partnerAdminRoom() {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Chat room",
                messagingService.getOrCreatePartnerAdminRoom(SecurityUtils.currentUserId())));
    }

    @GetMapping("/rooms/{roomId}")
    public ResponseEntity<ApiResponse<PageResponse<MessageResponse>>> messages(
            @PathVariable UUID roomId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.success("Messages",
                messagingService.getMessages(roomId, SecurityUtils.currentUserId(), page, size)));
    }

    @PostMapping("/rooms/{roomId}")
    public ResponseEntity<ApiResponse<MessageResponse>> send(
            @PathVariable UUID roomId,
            @Valid @RequestBody SendMessageRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Message sent",
                messagingService.sendMessage(roomId, req, SecurityUtils.currentUserId())));
    }

    @PostMapping("/rooms/{roomId}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable UUID roomId) {
        messagingService.markMessagesRead(roomId, SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Messages marked read", null));
    }
}
