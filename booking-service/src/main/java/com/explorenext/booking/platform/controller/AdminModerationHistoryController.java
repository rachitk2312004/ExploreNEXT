package com.explorenext.booking.platform.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.platform.dto.ModerationHistoryResponse;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.ModerationAuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/moderation-history")
@RequiredArgsConstructor
@Tag(name = "Moderation History (Admin)", description = "Reusable moderation audit trail for any platform listing")
public class AdminModerationHistoryController {
    private final ModerationAuditService auditService;

    @GetMapping
    @Operation(summary = "List moderation history for an entity (hotel, hostel, taxi, …)")
    public ResponseEntity<ApiResponse<PageResponse<ModerationHistoryResponse>>> history(
            @RequestParam PlatformEntityType entityType,
            @RequestParam UUID entityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Moderation history",
                auditService.history(entityType, entityId, page, size)));
    }
}
