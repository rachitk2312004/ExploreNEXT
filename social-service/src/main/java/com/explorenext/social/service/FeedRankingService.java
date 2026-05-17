package com.explorenext.social.service;

import com.explorenext.social.document.Post;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class FeedRankingService {

    public double computeTrendingScore(Post post) {
        double engagement = post.getLikeCount() * 2.0
                + post.getCommentCount() * 3.0
                + post.getSaveCount()
                + post.getShareCount();
        double recency = recencyFactor(post.getCreatedAt());
        return engagement * recency;
    }

    public double recencyFactor(Instant createdAt) {
        if (createdAt == null) {
            return 1.0;
        }
        long hours = Math.max(0, Duration.between(createdAt, Instant.now()).toHours());
        return 1.0 / (1.0 + hours / 24.0);
    }

    public List<Post> rankPosts(List<Post> posts) {
        return posts.stream()
                .peek(p -> p.setTrendingScore(computeTrendingScore(p)))
                .sorted(Comparator.comparingDouble(Post::getTrendingScore).reversed())
                .toList();
    }
}
