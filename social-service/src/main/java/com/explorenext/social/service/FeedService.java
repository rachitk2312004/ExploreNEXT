package com.explorenext.social.service;

import com.explorenext.social.document.Post;
import com.explorenext.social.dto.response.CursorPageResponse;
import com.explorenext.social.dto.response.PostResponse;
import com.explorenext.social.enums.PostStatus;
import com.explorenext.social.repository.mongo.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FeedService {
    private final PostService postService;
    private final PostRepository postRepository;
    private final FeedRankingService feedRankingService;
    private final SocialMapper mapper;

    public CursorPageResponse<PostResponse> personalizedFeed(Optional<UUID> userId, String cursor, int size) {
        return postService.getFeed(cursor, size);
    }

    @Cacheable(cacheNames = "trendingFeed", key = "#size")
    public CursorPageResponse<PostResponse> trendingFeed(int size) {
        List<Post> posts = postRepository.findByStatusOrderByCreatedAtDesc(
                PostStatus.ACTIVE, PageRequest.of(0, Math.max(size, 20) * 3));
        List<Post> ranked = feedRankingService.rankPosts(posts);
        List<Post> top = ranked.size() > size ? ranked.subList(0, size) : ranked;
        return CursorPageResponse.<PostResponse>builder()
                .content(top.stream().map(mapper::toPost).toList())
                .hasMore(ranked.size() > size)
                .size(top.size())
                .build();
    }
}
