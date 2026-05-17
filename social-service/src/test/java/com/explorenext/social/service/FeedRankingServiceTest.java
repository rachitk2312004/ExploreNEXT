package com.explorenext.social.service;

import com.explorenext.social.document.Post;
import com.explorenext.social.enums.PostStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FeedRankingServiceTest {

    private FeedRankingService feedRankingService;

    @BeforeEach
    void setUp() {
        feedRankingService = new FeedRankingService();
    }

    @Test
    void computeTrendingScore_weightsEngagementAndRecency() {
        Post recent = post(10, 5, 3, 2, Instant.now().minus(1, ChronoUnit.HOURS));
        Post older = post(10, 5, 3, 2, Instant.now().minus(48, ChronoUnit.HOURS));
        double recentScore = feedRankingService.computeTrendingScore(recent);
        double olderScore = feedRankingService.computeTrendingScore(older);
        assertThat(recentScore).isGreaterThan(olderScore);
    }

    @Test
    void rankPosts_ordersByTrendingScoreDescending() {
        Post low = post(1, 0, 0, 0, Instant.now().minus(72, ChronoUnit.HOURS));
        Post high = post(50, 20, 10, 5, Instant.now());
        List<Post> ranked = feedRankingService.rankPosts(List.of(low, high));
        assertThat(ranked.get(0).getLikeCount()).isEqualTo(50);
        assertThat(ranked.get(0).getTrendingScore()).isGreaterThan(ranked.get(1).getTrendingScore());
    }

    private Post post(long likes, long comments, long saves, long shares, Instant createdAt) {
        return Post.builder()
                .userId(UUID.randomUUID())
                .authorName("Tester")
                .caption("Test")
                .status(PostStatus.ACTIVE)
                .likeCount(likes)
                .commentCount(comments)
                .saveCount(saves)
                .shareCount(shares)
                .createdAt(createdAt)
                .build();
    }
}
