package com.explorenext.social.service;

import com.explorenext.social.document.Like;
import com.explorenext.social.document.Post;
import com.explorenext.social.document.Save;
import com.explorenext.social.document.Share;
import com.explorenext.social.dto.request.LikeRequest;
import com.explorenext.social.dto.request.SavePostRequest;
import com.explorenext.social.dto.request.SharePostRequest;
import com.explorenext.social.dto.response.InteractionResponse;
import com.explorenext.social.enums.LikeTargetType;
import com.explorenext.social.enums.NotificationType;
import com.explorenext.social.exception.SocialException;
import com.explorenext.social.repository.mongo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InteractionService {
    private final LikeRepository likeRepository;
    private final SaveRepository saveRepository;
    private final ShareRepository shareRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostService postService;
    private final NotificationService notificationService;
    private final UserStatusGuard userStatusGuard;

    public InteractionResponse like(UUID userId, LikeRequest request) {
        userStatusGuard.ensureActive(userId);
        if (likeRepository.existsByUserIdAndTargetTypeAndTargetId(userId, request.getTargetType(), request.getTargetId())) {
            return InteractionResponse.builder().active(true).build();
        }
        Like like = Like.builder()
                .userId(userId)
                .targetId(request.getTargetId())
                .targetType(request.getTargetType())
                .postId(request.getPostId())
                .commentId(request.getTargetType() == LikeTargetType.COMMENT ? request.getTargetId() : null)
                .createdAt(Instant.now())
                .build();
        try {
            likeRepository.save(like);
        } catch (DuplicateKeyException e) {
            return InteractionResponse.builder().active(true).build();
        }
        if (request.getTargetType() == LikeTargetType.POST) {
            incrementPostLike(request.getTargetId(), userId);
        } else {
            commentRepository.findById(request.getTargetId()).ifPresent(c -> {
                c.setLikeCount(c.getLikeCount() + 1);
                commentRepository.save(c);
            });
        }
        return InteractionResponse.builder().active(true).build();
    }

    public InteractionResponse unlike(UUID userId, LikeRequest request) {
        likeRepository.findByUserIdAndTargetTypeAndTargetId(userId, request.getTargetType(), request.getTargetId())
                .ifPresent(like -> {
                    likeRepository.delete(like);
                    if (request.getTargetType() == LikeTargetType.POST) {
                        postRepository.findById(request.getTargetId()).ifPresent(p -> {
                            p.setLikeCount(Math.max(0, p.getLikeCount() - 1));
                            postRepository.save(p);
                        });
                    } else {
                        commentRepository.findById(request.getTargetId()).ifPresent(c -> {
                            c.setLikeCount(Math.max(0, c.getLikeCount() - 1));
                            commentRepository.save(c);
                        });
                    }
                });
        return InteractionResponse.builder().active(false).build();
    }

    public InteractionResponse save(UUID userId, String postId, SavePostRequest request) {
        userStatusGuard.ensureActive(userId);
        postService.requireActive(postId);
        if (saveRepository.existsByUserIdAndPostId(userId, postId)) {
            return InteractionResponse.builder().active(true).build();
        }
        Save save = Save.builder()
                .userId(userId)
                .postId(postId)
                .collectionName(request != null ? request.getCollectionName() : null)
                .createdAt(Instant.now())
                .build();
        try {
            saveRepository.save(save);
        } catch (DuplicateKeyException e) {
            return InteractionResponse.builder().active(true).build();
        }
        postRepository.findById(postId).ifPresent(p -> {
            p.setSaveCount(p.getSaveCount() + 1);
            postRepository.save(p);
        });
        return InteractionResponse.builder().active(true).build();
    }

    public InteractionResponse share(UUID userId, String postId, SharePostRequest request) {
        userStatusGuard.ensureActive(userId);
        Post post = postService.requireActive(postId);
        shareRepository.save(Share.builder()
                .userId(userId)
                .postId(postId)
                .shareType(request.getShareType())
                .createdAt(Instant.now())
                .build());
        post.setShareCount(post.getShareCount() + 1);
        postRepository.save(post);
        if (!post.getUserId().equals(userId)) {
            notificationService.create(post.getUserId(), NotificationType.SHARE,
                    "Post shared", "Someone shared your post", postId);
        }
        return InteractionResponse.builder().active(true).count(post.getShareCount()).build();
    }

    private void incrementPostLike(String postId, UUID actorId) {
        Post post = postService.requireActive(postId);
        post.setLikeCount(post.getLikeCount() + 1);
        postRepository.save(post);
        if (!post.getUserId().equals(actorId)) {
            notificationService.create(post.getUserId(), NotificationType.LIKE,
                    "New like", "Someone liked your post", postId);
        }
    }
}
