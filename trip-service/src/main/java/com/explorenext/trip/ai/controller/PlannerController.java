package com.explorenext.trip.ai.controller;

import com.explorenext.trip.ai.dto.request.CreatePlannerSessionRequest;
import com.explorenext.trip.ai.dto.request.PlannerChatRequest;
import com.explorenext.trip.ai.dto.response.PlannerChatResponse;
import com.explorenext.trip.ai.dto.response.PlannerSessionResponse;
import com.explorenext.trip.ai.export.PlanExportService;
import com.explorenext.trip.ai.planner.AiChatService;
import com.explorenext.trip.ai.planner.AiPlannerService;
import com.explorenext.trip.dto.response.ApiResponse;
import com.explorenext.trip.dto.response.PageResponse;
import com.explorenext.trip.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/planner")
@RequiredArgsConstructor
@Tag(name = "AI Travel Planner")
public class PlannerController {
    private final AiPlannerService plannerService;
    private final AiChatService chatService;
    private final PlanExportService exportService;

    @PostMapping("/sessions")
    @Operation(summary = "Create AI planner session from natural language prompt")
    public ResponseEntity<ApiResponse<PlannerSessionResponse>> createSession(
            @Valid @RequestBody CreatePlannerSessionRequest req) {
        var session = plannerService.createSession(SecurityUtils.currentUserId(), req.getPrompt());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Session created", session));
    }

    @PostMapping("/sessions/{id}/plan")
    @Operation(summary = "Generate trip plan for session")
    public ResponseEntity<ApiResponse<PlannerSessionResponse>> plan(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Plan generated",
                plannerService.plan(id, SecurityUtils.currentUserId())));
    }

    @PostMapping("/sessions/{id}/chat")
    @Operation(summary = "Chat to refine the plan")
    public ResponseEntity<ApiResponse<PlannerChatResponse>> chat(
            @PathVariable UUID id, @Valid @RequestBody PlannerChatRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Chat response",
                chatService.chat(id, SecurityUtils.currentUserId(), req.getMessage())));
    }

    @GetMapping("/sessions/{id}")
    public ResponseEntity<ApiResponse<PlannerSessionResponse>> getSession(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Session",
                plannerService.getSession(id, SecurityUtils.currentUserId())));
    }

    @GetMapping("/sessions/mine")
    public ResponseEntity<ApiResponse<PageResponse<PlannerSessionResponse>>> mySessions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("My planner sessions",
                plannerService.listUserSessions(SecurityUtils.currentUserId(), page, size)));
    }

    @PostMapping("/sessions/{id}/duplicate")
    public ResponseEntity<ApiResponse<PlannerSessionResponse>> duplicate(@PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Session duplicated",
                plannerService.duplicateSession(id, SecurityUtils.currentUserId())));
    }

    @GetMapping(value = "/sessions/{id}/export/html", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> exportHtml(@PathVariable UUID id) {
        return ResponseEntity.ok(exportService.exportHtml(id, SecurityUtils.currentUserId()));
    }

    @GetMapping("/shared/{token}")
    public ResponseEntity<ApiResponse<PlannerSessionResponse>> shared(@PathVariable String token) {
        return ResponseEntity.ok(ApiResponse.success("Shared plan", plannerService.getByShareToken(token)));
    }
}
