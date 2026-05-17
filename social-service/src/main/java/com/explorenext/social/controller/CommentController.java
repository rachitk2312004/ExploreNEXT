package com.explorenext.social.controller;

import com.explorenext.social.dto.request.CreateCommentRequest;
import com.explorenext.social.dto.response.ApiResponse;
import com.explorenext.social.dto.response.CommentResponse;
import com.explorenext.social.security.SecurityUtils;
import com.explorenext.social.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/posts/{postId}/comments")
@RequiredArgsConstructor
public class CommentController {
    private final CommentService commentService;

    @PostMapping
    public ResponseEntity<ApiResponse<CommentResponse>> comment(
            @PathVariable String postId, @Valid @RequestBody CreateCommentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Comment added",
                commentService.addComment(postId, SecurityUtils.currentUserId(), request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CommentResponse>>> list(
            @PathVariable String postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Comments",
                commentService.listComments(postId, page, size)));
    }

    @PostMapping("/{parentId}/replies")
    public ResponseEntity<ApiResponse<CommentResponse>> reply(
            @PathVariable String postId,
            @PathVariable String parentId,
            @Valid @RequestBody CreateCommentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Reply added",
                commentService.reply(postId, parentId, SecurityUtils.currentUserId(), request)));
    }
}
