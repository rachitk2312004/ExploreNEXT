package com.explorenext.social.controller;

import com.explorenext.social.dto.request.CreatePostRequest;
import com.explorenext.social.dto.response.ApiResponse;
import com.explorenext.social.dto.response.CursorPageResponse;
import com.explorenext.social.dto.response.PostResponse;
import com.explorenext.social.security.SecurityUtils;
import com.explorenext.social.service.FeedService;
import com.explorenext.social.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PostController {
    private final PostService postService;
    private final FeedService feedService;

    @PostMapping(value = "/posts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PostResponse>> create(
            @Valid @RequestPart("post") CreatePostRequest request,
            @RequestPart(value = "media", required = false) List<MultipartFile> media) {
        var userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(ApiResponse.success("Post created",
                postService.create(userId, request, media)));
    }

    @GetMapping("/feed")
    public ResponseEntity<ApiResponse<CursorPageResponse<PostResponse>>> feed(
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size) {
        Optional<java.util.UUID> userId = SecurityUtils.optionalUserId();
        return ResponseEntity.ok(ApiResponse.success("Feed",
                feedService.personalizedFeed(userId, cursor, size)));
    }

    @GetMapping("/feed/trending")
    public ResponseEntity<ApiResponse<CursorPageResponse<PostResponse>>> trending(
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Trending feed", feedService.trendingFeed(size)));
    }

    @DeleteMapping("/posts/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        var userId = SecurityUtils.currentUserId();
        postService.delete(id, userId, SecurityUtils.hasRole("ADMIN"));
        return ResponseEntity.ok(ApiResponse.success("Post deleted", null));
    }
}
