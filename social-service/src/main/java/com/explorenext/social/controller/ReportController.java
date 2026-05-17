package com.explorenext.social.controller;

import com.explorenext.social.dto.request.CreateReportRequest;
import com.explorenext.social.dto.response.ApiResponse;
import com.explorenext.social.dto.response.ReportResponse;
import com.explorenext.social.security.SecurityUtils;
import com.explorenext.social.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reportService;

    @PostMapping
    public ResponseEntity<ApiResponse<ReportResponse>> report(@Valid @RequestBody CreateReportRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Report submitted",
                reportService.create(SecurityUtils.currentUserId(), request)));
    }
}
