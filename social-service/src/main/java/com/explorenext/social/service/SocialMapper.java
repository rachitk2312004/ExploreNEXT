package com.explorenext.social.service;

import com.explorenext.social.document.*;
import com.explorenext.social.dto.response.*;
import com.explorenext.social.entity.Report;
import com.explorenext.social.entity.VerifiedReview;
import org.springframework.stereotype.Component;

@Component
public class SocialMapper {

    public PostResponse toPost(Post post) {
        return PostResponse.builder()
                .id(post.getId())
                .userId(post.getUserId())
                .authorName(post.getAuthorName())
                .caption(post.getCaption())
                .hashtags(post.getHashtags())
                .media(post.getMedia())
                .taggedPlaceId(post.getTaggedPlaceId())
                .taggedPlaceName(post.getTaggedPlaceName())
                .taggedPlaceSlug(post.getTaggedPlaceSlug())
                .likeCount(post.getLikeCount())
                .commentCount(post.getCommentCount())
                .saveCount(post.getSaveCount())
                .shareCount(post.getShareCount())
                .trendingScore(post.getTrendingScore())
                .status(post.getStatus())
                .createdAt(post.getCreatedAt())
                .build();
    }

    public CommentResponse toComment(Comment comment) {
        return CommentResponse.builder()
                .id(comment.getId())
                .postId(comment.getPostId())
                .userId(comment.getUserId())
                .authorName(comment.getAuthorName())
                .content(comment.getContent())
                .parentId(comment.getParentId())
                .likeCount(comment.getLikeCount())
                .createdAt(comment.getCreatedAt())
                .build();
    }

    public NotificationResponse toNotification(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .userId(n.getUserId())
                .type(n.getType())
                .title(n.getTitle())
                .body(n.getBody())
                .referenceId(n.getReferenceId())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }

    public VerifiedReviewResponse toReview(VerifiedReview r) {
        return VerifiedReviewResponse.builder()
                .id(r.getId())
                .userId(r.getUserId())
                .placeId(r.getPlaceId())
                .placeName(r.getPlaceName())
                .placeSlug(r.getPlaceSlug())
                .bookingId(r.getBookingId())
                .rating(r.getRating())
                .title(r.getTitle())
                .body(r.getBody())
                .mediaUrls(r.getMediaUrls())
                .travelTips(r.getTravelTips())
                .status(r.getStatus())
                .verifiedTraveler(r.isVerifiedTraveler())
                .createdAt(r.getCreatedAt())
                .build();
    }

    public ReportResponse toReport(Report r) {
        return ReportResponse.builder()
                .id(r.getId())
                .reporterId(r.getReporterId())
                .entityType(r.getEntityType())
                .entityId(r.getEntityId())
                .reason(r.getReason())
                .priority(r.getPriority())
                .status(r.getStatus())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
