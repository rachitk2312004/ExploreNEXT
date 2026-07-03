package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.PartnerModerationRequest;
import com.explorenext.booking.dto.request.RequestDocumentsRequest;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PartnerResponse;
import com.explorenext.booking.dto.response.PartnerStatusHistoryResponse;
import com.explorenext.booking.enums.PartnerStatus;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.PartnerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/partners")
@RequiredArgsConstructor
@Tag(name = "Admin Partners")
public class AdminPartnerController {
    private final PartnerService partnerService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<PartnerResponse>>> list(
            @RequestParam PartnerStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Partners", partnerService.listByStatus(status, page, size)));
    }

    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<PageResponse<PartnerResponse>>> pending(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Pending partners", partnerService.listPending(page, size)));
    }

    @GetMapping("/{partnerId}/history")
    public ResponseEntity<ApiResponse<List<PartnerStatusHistoryResponse>>> history(@PathVariable UUID partnerId) {
        return ResponseEntity.ok(ApiResponse.success("Status history", partnerService.getStatusHistory(partnerId)));
    }

    @PostMapping("/{partnerId}/review")
    public ResponseEntity<ApiResponse<PartnerResponse>> markUnderReview(@PathVariable UUID partnerId) {
        return ResponseEntity.ok(ApiResponse.success("Partner under review",
                partnerService.markUnderReview(partnerId, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{partnerId}/request-documents")
    public ResponseEntity<ApiResponse<PartnerResponse>> requestDocuments(
            @PathVariable UUID partnerId,
            @Valid @RequestBody RequestDocumentsRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Documents requested",
                partnerService.requestDocuments(partnerId, req.getNote(), SecurityUtils.currentUserId())));
    }

    @PostMapping("/{partnerId}/approve")
    public ResponseEntity<ApiResponse<PartnerResponse>> approve(@PathVariable UUID partnerId) {
        return ResponseEntity.ok(ApiResponse.success("Partner approved",
                partnerService.approve(partnerId, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{partnerId}/reject")
    public ResponseEntity<ApiResponse<PartnerResponse>> reject(
            @PathVariable UUID partnerId,
            @RequestBody PartnerModerationRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Partner rejected",
                partnerService.reject(partnerId, req, SecurityUtils.currentUserId())));
    }

    @PostMapping("/{partnerId}/suspend")
    public ResponseEntity<ApiResponse<PartnerResponse>> suspend(@PathVariable UUID partnerId) {
        return ResponseEntity.ok(ApiResponse.success("Partner suspended",
                partnerService.suspend(partnerId, SecurityUtils.currentUserId())));
    }
}
