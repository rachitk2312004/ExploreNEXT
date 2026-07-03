package com.explorenext.booking.controller;

import com.explorenext.booking.dto.request.PartnerRegisterRequest;
import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PartnerResponse;
import com.explorenext.booking.enums.DocumentType;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.service.CloudinaryDocumentService;
import com.explorenext.booking.service.PartnerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/partners")
@RequiredArgsConstructor
@Tag(name = "Partners")
public class PartnerController {
    private final PartnerService partnerService;
    private final CloudinaryDocumentService documentService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<PartnerResponse>> register(@Valid @RequestBody PartnerRegisterRequest req) {
        var response = partnerService.register(req, SecurityUtils.currentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Partner registered", response));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<PartnerResponse>> profile() {
        return ResponseEntity.ok(ApiResponse.success("Partner profile", partnerService.getProfile(SecurityUtils.currentUserId())));
    }

    @PostMapping("/resubmit")
    public ResponseEntity<ApiResponse<PartnerResponse>> resubmit() {
        return ResponseEntity.ok(ApiResponse.success("Application resubmitted",
                partnerService.resubmit(SecurityUtils.currentUserId())));
    }

    @PostMapping(value = "/{partnerId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Void>> uploadDocument(
            @PathVariable UUID partnerId,
            @RequestParam MultipartFile file,
            @RequestParam DocumentType type) {
        documentService.upload(partnerId, SecurityUtils.currentUserId(), file, type);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Document uploaded", null));
    }
}
