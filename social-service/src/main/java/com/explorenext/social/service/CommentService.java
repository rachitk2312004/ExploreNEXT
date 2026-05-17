package com.explorenext.social.service;

import com.explorenext.social.document.Comment;
import com.explorenext.social.document.Post;
import com.explorenext.social.dto.request.CreateCommentRequest;
import com.explorenext.social.dto.response.CommentResponse;
import com.explorenext.social.enums.NotificationType;
import com.explorenext.social.exception.SocialException;
import com.explorenext.social.repository.mongo.CommentRepository;
import com.explorenext.social.repository.mongo.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final PostService postService;
    private final NotificationService notificationService;
    private final SocialMapper mapper;
    private final UserStatusGuard userStatusGuard;
    private final SimpMessagingTemplate messagingTemplate;

    public CommentResponse addComment(String postId, UUID userId, CreateCommentRequest request) {
        userStatusGuard.ensureActive(userId);
        Post post = postService.requireActive(postId);
        Comment comment = Comment.builder()
                .postId(postId)
                .userId(userId)
                .authorName(request.getAuthorName())
                .content(request.getContent())
                .createdAt(Instant.now())
                .build();
        Comment saved = commentRepository.save(comment);
        post.setCommentCount(post.getCommentCount() + 1);
        postRepository.save(post);
        notifyPostAuthor(post, userId, saved.getId());
        messagingTemplate.convertAndSend("/topic/posts/" + postId + "/comments", mapper.toComment(saved));
        return mapper.toComment(saved);
    }

    public CommentResponse reply(String postId, String parentId, UUID userId, CreateCommentRequest request) {
        userStatusGuard.ensureActive(userId);
        Comment parent = commentRepository.findById(parentId)
                .orElseThrow(() -> new SocialException("Parent comment not found", HttpStatus.NOT_FOUND));
        if (!parent.getPostId().equals(postId)) {
            throw new SocialException("Parent comment does not belong to post", HttpStatus.BAD_REQUEST);
        }
        Post post = postService.requireActive(postId);
        Comment reply = Comment.builder()
                .postId(postId)
                .userId(userId)
                .authorName(request.getAuthorName())
                .content(request.getContent())
                .parentId(parentId)
                .createdAt(Instant.now())
                .build();
        Comment saved = commentRepository.save(reply);
        post.setCommentCount(post.getCommentCount() + 1);
        postRepository.save(post);
        notificationService.create(parent.getUserId(), NotificationType.REPLY,
                "New reply", request.getContent(), saved.getId());
        messagingTemplate.convertAndSend("/topic/posts/" + postId + "/comments", mapper.toComment(saved));
        return mapper.toComment(saved);
    }

    public List<CommentResponse> listComments(String postId, int page, int size) {
        postService.requireActive(postId);
        return commentRepository.findByPostIdAndParentIdIsNullOrderByCreatedAtDesc(postId, PageRequest.of(page, size))
                .stream()
                .map(c -> {
                    CommentResponse resp = mapper.toComment(c);
                    resp.setReplies(commentRepository.findByParentIdOrderByCreatedAtAsc(c.getId()).stream()
                            .map(mapper::toComment).toList());
                    return resp;
                })
                .toList();
    }

    private void notifyPostAuthor(Post post, UUID actorId, String commentId) {
        if (!post.getUserId().equals(actorId)) {
            notificationService.create(post.getUserId(), NotificationType.COMMENT,
                    "New comment", "Someone commented on your post", commentId);
        }
    }
}
