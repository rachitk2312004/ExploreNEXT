package com.explorenext.trip.ai.controller;

import com.explorenext.trip.ai.dto.response.ImpressionResponse;
import com.explorenext.trip.ai.service.PartnerAiService;
import com.explorenext.trip.dto.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/partner/ai")
@RequiredArgsConstructor
@Tag(name = "Partner AI Insights")
@PreAuthorize("hasRole('PARTNER')")
public class PartnerAiController {
    private final PartnerAiService partnerAiService;

    @GetMapping("/impressions")
    @Operation(summary = "AI recommendation impressions for partner listings")
    public ResponseEntity<ApiResponse<List<ImpressionResponse>>> impressions(
            @RequestParam UUID partnerId) {
        UUID pid = partnerAiService.resolvePartnerId(partnerId);
        return ResponseEntity.ok(ApiResponse.success("Impressions", partnerAiService.getImpressions(pid)));
    }

    @GetMapping("/conversions")
    @Operation(summary = "Booked conversions from AI recommendations")
    public ResponseEntity<ApiResponse<List<ImpressionResponse>>> conversions(
            @RequestParam UUID partnerId) {
        UUID pid = partnerAiService.resolvePartnerId(partnerId);
        return ResponseEntity.ok(ApiResponse.success("Conversions", partnerAiService.getConversions(pid)));
    }
}
