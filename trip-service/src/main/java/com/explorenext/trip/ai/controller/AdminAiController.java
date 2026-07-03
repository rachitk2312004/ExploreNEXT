package com.explorenext.trip.ai.controller;

import com.explorenext.trip.ai.dto.response.AiAnalyticsResponse;
import com.explorenext.trip.ai.service.AdminAiService;
import com.explorenext.trip.dto.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/ai")
@RequiredArgsConstructor
@Tag(name = "Admin AI Analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAiController {
    private final AdminAiService adminAiService;

    @GetMapping("/analytics")
    @Operation(summary = "Popular destinations and recent AI prompts (ADMIN role required)")
    public ResponseEntity<ApiResponse<AiAnalyticsResponse>> analytics() {
        return ResponseEntity.ok(ApiResponse.success("AI analytics", adminAiService.getAnalytics()));
    }
}
