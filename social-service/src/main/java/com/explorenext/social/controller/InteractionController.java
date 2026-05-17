package com.explorenext.social.controller;

import com.explorenext.social.dto.request.LikeRequest;
import com.explorenext.social.enums.LikeTargetType;
import com.explorenext.social.dto.request.SavePostRequest;
import com.explorenext.social.dto.request.SharePostRequest;
import com.explorenext.social.dto.response.ApiResponse;
import com.explorenext.social.dto.response.InteractionResponse;
import com.explorenext.social.security.SecurityUtils;
import com.explorenext.social.service.InteractionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InteractionController {
    private final InteractionService interactionService;

    @PostMapping("/posts/{postId}/like")
    public ResponseEntity<ApiResponse<InteractionResponse>> likePost(
            @PathVariable String postId, @Valid @RequestBody LikeRequest request) {
        request.setTargetId(postId);
        request.setPostId(postId);
        request.setTargetType(LikeTargetType.POST);
        return ResponseEntity.ok(ApiResponse.success("Liked",
                interactionService.like(SecurityUtils.currentUserId(), request)));
    }

    @DeleteMapping("/posts/{postId}/like")
    public ResponseEntity<ApiResponse<InteractionResponse>> unlikePost(
            @PathVariable String postId, @Valid @RequestBody LikeRequest request) {
        request.setTargetId(postId);
        request.setTargetType(LikeTargetType.POST);
        return ResponseEntity.ok(ApiResponse.success("Unliked",
                interactionService.unlike(SecurityUtils.currentUserId(), request)));
    }

    @PostMapping("/posts/{postId}/save")
    public ResponseEntity<ApiResponse<InteractionResponse>> save(
            @PathVariable String postId, @RequestBody(required = false) SavePostRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Saved",
                interactionService.save(SecurityUtils.currentUserId(), postId, request)));
    }

    @PostMapping("/posts/{postId}/share")
    public ResponseEntity<ApiResponse<InteractionResponse>> share(
            @PathVariable String postId, @Valid @RequestBody SharePostRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Shared",
                interactionService.share(SecurityUtils.currentUserId(), postId, request)));
    }
}
