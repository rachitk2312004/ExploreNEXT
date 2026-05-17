package com.explorenext.social.service;

import com.explorenext.social.dto.response.AdminAnalyticsResponse;
import com.explorenext.social.entity.AnalyticsSnapshot;
import com.explorenext.social.enums.AnalyticsPeriod;
import com.explorenext.social.enums.PostStatus;
import com.explorenext.social.enums.ReportStatus;
import com.explorenext.social.enums.ReviewStatus;
import com.explorenext.social.repository.AnalyticsSnapshotRepository;
import com.explorenext.social.repository.ReportRepository;
import com.explorenext.social.repository.VerifiedReviewRepository;
import com.explorenext.social.repository.mongo.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdminAnalyticsService {
    private final AnalyticsSnapshotRepository snapshotRepository;
    private final VerifiedReviewRepository reviewRepository;
    private final ReportRepository reportRepository;
    private final PostRepository postRepository;

    public AdminAnalyticsResponse analytics(AnalyticsPeriod period) {
        String periodKey = period.name();
        Map<String, Object> metrics = snapshotRepository
                .findBySnapshotDateAndPeriodAndDeletedFalse(LocalDate.now(), periodKey)
                .map(AnalyticsSnapshot::getMetricsJson)
                .orElseGet(() -> aggregateLive(period));
        return AdminAnalyticsResponse.builder()
                .period(periodKey)
                .metrics(metrics)
                .liveCounts(liveCounts())
                .build();
    }

    private Map<String, Object> aggregateLive(AnalyticsPeriod period) {
        Map<String, Object> m = new HashMap<>();
        m.put("pendingReviews", reviewRepository.findByStatusAndDeletedFalse(
                ReviewStatus.PENDING, PageRequest.of(0, 1)).getTotalElements());
        m.put("openReports", reportRepository.findByStatusAndDeletedFalseOrderByCreatedAtDesc(
                ReportStatus.OPEN, PageRequest.of(0, 1)).getTotalElements());
        m.put("period", period.name());
        return m;
    }

    private Map<String, Object> liveCounts() {
        Map<String, Object> live = new HashMap<>();
        live.put("activePosts", postRepository.findByStatusOrderByCreatedAtDesc(
                PostStatus.ACTIVE, PageRequest.of(0, 1)).size());
        live.put("pendingReviews", reviewRepository.findByStatusAndDeletedFalse(
                ReviewStatus.PENDING, PageRequest.of(0, 1)).getTotalElements());
        live.put("openReports", reportRepository.findByStatusAndDeletedFalseOrderByCreatedAtDesc(
                ReportStatus.OPEN, PageRequest.of(0, 1)).getTotalElements());
        return live;
    }
}
