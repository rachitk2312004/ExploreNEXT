package com.explorenext.social.service;

import com.explorenext.social.dto.request.ModerateReviewRequest;
import com.explorenext.social.dto.request.SuspendUserRequest;
import com.explorenext.social.dto.response.PageResponse;
import com.explorenext.social.dto.response.VerifiedReviewResponse;
import com.explorenext.social.entity.AdminAction;
import com.explorenext.social.entity.ModerationLog;
import com.explorenext.social.entity.UserStatus;
import com.explorenext.social.entity.VerifiedReview;
import com.explorenext.social.enums.NotificationType;
import com.explorenext.social.enums.ReviewStatus;
import com.explorenext.social.exception.SocialException;
import com.explorenext.social.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ModerationService {
    private final VerifiedReviewRepository reviewRepository;
    private final ModerationLogRepository moderationLogRepository;
    private final AdminActionRepository adminActionRepository;
    private final UserStatusRepository userStatusRepository;
    private final PostService postService;
    private final NotificationService notificationService;
    private final SocialMapper mapper;

    public PageResponse<VerifiedReviewResponse> moderationQueue(int page, int size) {
        var result = reviewRepository.findByStatusAndDeletedFalse(ReviewStatus.PENDING,
                PageRequest.of(page, size, Sort.by("createdAt").ascending()));
        return PageResponse.from(result.map(mapper::toReview));
    }

    @Transactional
    public VerifiedReviewResponse approveReview(UUID reviewId, UUID moderatorId) {
        VerifiedReview review = loadReview(reviewId);
        review.setStatus(ReviewStatus.APPROVED);
        review.setModeratedBy(moderatorId);
        reviewRepository.save(review);
        log(moderatorId, "REVIEW", reviewId.toString(), "APPROVE", null);
        recordAdmin(moderatorId, "APPROVE_REVIEW", "REVIEW", reviewId.toString());
        notificationService.create(review.getUserId(), NotificationType.REVIEW_APPROVED,
                "Review approved", "Your verified review was approved", reviewId.toString());
        return mapper.toReview(review);
    }

    @Transactional
    public VerifiedReviewResponse rejectReview(UUID reviewId, UUID moderatorId, ModerateReviewRequest request) {
        VerifiedReview review = loadReview(reviewId);
        review.setStatus(ReviewStatus.REJECTED);
        review.setModeratedBy(moderatorId);
        review.setRejectionReason(request != null ? request.getRejectionReason() : "Rejected by moderator");
        reviewRepository.save(review);
        log(moderatorId, "REVIEW", reviewId.toString(), "REJECT", review.getRejectionReason());
        recordAdmin(moderatorId, "REJECT_REVIEW", "REVIEW", reviewId.toString());
        notificationService.create(review.getUserId(), NotificationType.REVIEW_REJECTED,
                "Review rejected", review.getRejectionReason(), reviewId.toString());
        return mapper.toReview(review);
    }

    @Transactional
    public void removePost(String postId, UUID adminId) {
        postService.delete(postId, adminId, true);
        log(adminId, "POST", postId, "REMOVE", "Admin removed post");
        recordAdmin(adminId, "REMOVE_POST", "POST", postId);
    }

    @Transactional
    public void suspendUser(UUID targetUserId, UUID adminId, SuspendUserRequest request) {
        UserStatus status = userStatusRepository.findByUserIdAndDeletedFalse(targetUserId)
                .orElse(UserStatus.builder().userId(targetUserId).build());
        status.setStatus(request.getStatus());
        status.setReason(request.getReason());
        status.setSuspendedUntil(request.getSuspendedUntil());
        userStatusRepository.save(status);
        log(adminId, "USER", targetUserId.toString(), "SUSPEND", request.getReason());
        recordAdmin(adminId, "SUSPEND_USER", "USER", targetUserId.toString());
        notificationService.create(targetUserId, NotificationType.MODERATION,
                "Account status updated", request.getReason(), targetUserId.toString());
    }

    private VerifiedReview loadReview(UUID reviewId) {
        return reviewRepository.findByIdAndDeletedFalse(reviewId)
                .orElseThrow(() -> new SocialException("Review not found", HttpStatus.NOT_FOUND));
    }

    private void log(UUID moderatorId, String entityType, String entityId, String action, String reason) {
        moderationLogRepository.save(ModerationLog.builder()
                .moderatorId(moderatorId)
                .entityType(entityType)
                .entityId(entityId)
                .action(action)
                .reason(reason)
                .metadata(Map.of("at", Instant.now().toString()))
                .build());
    }

    private void recordAdmin(UUID adminId, String actionType, String targetType, String targetId) {
        adminActionRepository.save(AdminAction.builder()
                .adminId(adminId)
                .actionType(actionType)
                .targetType(targetType)
                .targetId(targetId)
                .build());
    }
}
