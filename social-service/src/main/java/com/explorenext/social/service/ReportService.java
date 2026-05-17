package com.explorenext.social.service;

import com.explorenext.social.dto.request.CreateReportRequest;
import com.explorenext.social.dto.response.PageResponse;
import com.explorenext.social.dto.response.ReportResponse;
import com.explorenext.social.entity.Report;
import com.explorenext.social.enums.ReportPriority;
import com.explorenext.social.enums.ReportStatus;
import com.explorenext.social.repository.ReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReportService {
    private final ReportRepository reportRepository;
    private final SocialMapper mapper;

    @Transactional
    public ReportResponse create(UUID reporterId, CreateReportRequest request) {
        Report report = Report.builder()
                .reporterId(reporterId)
                .entityType(request.getEntityType())
                .entityId(request.getEntityId())
                .reason(request.getReason())
                .priority(request.getPriority() != null ? request.getPriority() : ReportPriority.MEDIUM)
                .status(ReportStatus.OPEN)
                .build();
        return mapper.toReport(reportRepository.save(report));
    }

    public PageResponse<ReportResponse> openQueue(int page, int size) {
        var result = reportRepository.findByStatusAndDeletedFalseOrderByCreatedAtDesc(
                ReportStatus.OPEN, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return PageResponse.from(result.map(mapper::toReport));
    }
}
