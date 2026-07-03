package com.explorenext.booking.platform.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.platform.dto.DocumentResponse;
import com.explorenext.booking.platform.enums.DocumentCategory;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.DocumentService;
import com.explorenext.booking.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Reusable verification-document management for any listing")
public class DocumentController {
    private final DocumentService documentService;

    @GetMapping
    @Operation(summary = "List documents for an owned listing")
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> list(
            @RequestParam PlatformEntityType entityType,
            @RequestParam UUID entityId) {
        return ResponseEntity.ok(ApiResponse.success("Documents",
                documentService.list(entityType, entityId, SecurityUtils.currentUserId())));
    }

    @PostMapping(consumes = "multipart/form-data")
    @Operation(summary = "Upload a verification document for an owned listing")
    public ResponseEntity<ApiResponse<DocumentResponse>> upload(
            @RequestParam PlatformEntityType entityType,
            @RequestParam UUID entityId,
            @RequestParam DocumentCategory category,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success("Document uploaded",
                documentService.upload(entityType, entityId, category, file, SecurityUtils.currentUserId())));
    }

    @PutMapping(value = "/{id}", consumes = "multipart/form-data")
    @Operation(summary = "Replace a document's file (resets it to pending review)")
    public ResponseEntity<ApiResponse<DocumentResponse>> replace(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success("Document replaced",
                documentService.replace(id, file, SecurityUtils.currentUserId())));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a document")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        documentService.delete(id, SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Document deleted", null));
    }
}
