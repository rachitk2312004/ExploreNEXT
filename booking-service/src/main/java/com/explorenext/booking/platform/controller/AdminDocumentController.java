package com.explorenext.booking.platform.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.platform.dto.DocumentResponse;
import com.explorenext.booking.platform.dto.DocumentReviewRequest;
import com.explorenext.booking.platform.enums.DocumentVerificationStatus;
import com.explorenext.booking.platform.service.DocumentService;
import com.explorenext.booking.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/documents")
@RequiredArgsConstructor
@Tag(name = "Documents (Admin)", description = "Review queue + approve/reject for verification documents")
public class AdminDocumentController {
    private final DocumentService documentService;

    @GetMapping
    @Operation(summary = "List documents by verification status (defaults to PENDING)")
    public ResponseEntity<ApiResponse<PageResponse<DocumentResponse>>> queue(
            @RequestParam(required = false) DocumentVerificationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Documents", documentService.adminQueue(status, page, size)));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a verification document")
    public ResponseEntity<ApiResponse<DocumentResponse>> approve(
            @PathVariable UUID id, @RequestBody(required = false) DocumentReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Document approved",
                documentService.approve(id, SecurityUtils.currentUserId(), req == null ? null : req.getNote())));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a verification document")
    public ResponseEntity<ApiResponse<DocumentResponse>> reject(
            @PathVariable UUID id, @RequestBody(required = false) DocumentReviewRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Document rejected",
                documentService.reject(id, SecurityUtils.currentUserId(), req == null ? null : req.getNote())));
    }
}
