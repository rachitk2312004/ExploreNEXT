package com.explorenext.social.service;

import com.explorenext.social.config.AppProperties;
import com.explorenext.social.document.Post;
import com.explorenext.social.dto.request.CreatePostRequest;
import com.explorenext.social.dto.response.CursorPageResponse;
import com.explorenext.social.dto.response.PostResponse;
import com.explorenext.social.enums.ActivityType;
import com.explorenext.social.enums.PostStatus;
import com.explorenext.social.exception.SocialException;
import com.explorenext.social.repository.mongo.ActivityFeedRepository;
import com.explorenext.social.repository.mongo.PostRepository;
import com.explorenext.social.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PostService {
    private final PostRepository postRepository;
    private final ActivityFeedRepository activityFeedRepository;
    private final CloudinaryMediaService cloudinaryMediaService;
    private final FeedRankingService feedRankingService;
    private final SocialMapper mapper;
    private final AppProperties props;
    private final UserStatusGuard userStatusGuard;

    public PostResponse create(UUID userId, CreatePostRequest request, List<MultipartFile> mediaFiles) {
        userStatusGuard.ensureActive(userId);
        var media = cloudinaryMediaService.uploadPostMedia(userId, mediaFiles);
        Post post = Post.builder()
                .userId(userId)
                .authorName(request.getAuthorName())
                .caption(request.getCaption())
                .hashtags(request.getHashtags() != null ? request.getHashtags() : List.of())
                .media(media)
                .taggedPlaceId(request.getTaggedPlaceId())
                .taggedPlaceName(request.getTaggedPlaceName())
                .taggedPlaceSlug(request.getTaggedPlaceSlug())
                .status(PostStatus.ACTIVE)
                .createdAt(Instant.now())
                .build();
        post.setTrendingScore(feedRankingService.computeTrendingScore(post));
        Post saved = postRepository.save(post);
        activityFeedRepository.save(com.explorenext.social.document.ActivityFeed.builder()
                .userId(userId)
                .activityType(ActivityType.POST_CREATED)
                .referenceId(saved.getId())
                .createdAt(Instant.now())
                .build());
        return mapper.toPost(saved);
    }

    public void delete(String postId, UUID userId, boolean admin) {
        Post post = postRepository.findByIdAndStatus(postId, PostStatus.ACTIVE)
                .orElseThrow(() -> new SocialException("Post not found", HttpStatus.NOT_FOUND));
        if (!admin && !post.getUserId().equals(userId)) {
            throw new SocialException("Not authorized", HttpStatus.FORBIDDEN);
        }
        post.setStatus(PostStatus.REMOVED);
        postRepository.save(post);
    }

    public CursorPageResponse<PostResponse> getFeed(String cursor, int size) {
        int pageSize = size > 0 ? size : props.getFeed().getPageSizeDefault();
        List<Post> posts;
        if (cursor != null && !cursor.isBlank()) {
            Instant cursorTime = Instant.parse(cursor);
            posts = new ArrayList<>(postRepository.findByStatusAndCreatedAtBeforeOrderByCreatedAtDesc(
                    PostStatus.ACTIVE, cursorTime, PageRequest.of(0, pageSize * 2)));
        } else {
            posts = new ArrayList<>(postRepository.findByStatusOrderByCreatedAtDesc(
                    PostStatus.ACTIVE, PageRequest.of(0, pageSize * 2)));
        }
        List<Post> ranked = feedRankingService.rankPosts(posts);
        List<Post> page = ranked.size() > pageSize ? ranked.subList(0, pageSize) : ranked;
        String nextCursor = page.isEmpty() ? null : page.get(page.size() - 1).getCreatedAt().toString();
        boolean hasMore = ranked.size() > pageSize;
        return CursorPageResponse.<PostResponse>builder()
                .content(page.stream().map(mapper::toPost).toList())
                .nextCursor(hasMore ? nextCursor : null)
                .hasMore(hasMore)
                .size(page.size())
                .build();
    }

    public Post requireActive(String postId) {
        return postRepository.findByIdAndStatus(postId, PostStatus.ACTIVE)
                .orElseThrow(() -> new SocialException("Post not found", HttpStatus.NOT_FOUND));
    }
}
