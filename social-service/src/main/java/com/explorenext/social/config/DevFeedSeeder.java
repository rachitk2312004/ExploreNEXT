package com.explorenext.social.config;

import com.explorenext.social.document.MediaItem;
import com.explorenext.social.document.Post;
import com.explorenext.social.enums.PostStatus;
import com.explorenext.social.repository.mongo.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Configuration
@Profile("dev")
@RequiredArgsConstructor
@Slf4j
public class DevFeedSeeder {
    private final PostRepository postRepository;

    @Bean
    CommandLineRunner seedFeed() {
        return args -> {
            if (postRepository.count() > 0) {
                return;
            }
            var demoUser = UUID.fromString("b0000000-0000-4000-8000-000000000001");
            postRepository.save(Post.builder()
                    .userId(demoUser)
                    .authorName("Travel Explorer")
                    .caption("Sunrise at Solang Valley — absolutely magical! #Manali #Snow")
                    .hashtags(List.of("Manali", "Snow", "Travel"))
                    .media(List.of(MediaItem.builder()
                            .url("https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=800")
                            .type("IMAGE")
                            .build()))
                    .taggedPlaceName("Solang Valley")
                    .taggedPlaceSlug("solang-valley-manali")
                    .likeCount(42)
                    .commentCount(8)
                    .saveCount(15)
                    .shareCount(3)
                    .trendingScore(120.5)
                    .status(PostStatus.ACTIVE)
                    .createdAt(Instant.now().minusSeconds(3600))
                    .build());
            postRepository.save(Post.builder()
                    .userId(demoUser)
                    .authorName("Himalayan Nomad")
                    .caption("Hidden cafe with the best momos in Old Manali ☕")
                    .hashtags(List.of("Cafes", "Foodie", "Manali"))
                    .media(List.of(MediaItem.builder()
                            .url("https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=800")
                            .type("IMAGE")
                            .build()))
                    .taggedPlaceName("Manali")
                    .likeCount(28)
                    .commentCount(5)
                    .saveCount(22)
                    .shareCount(1)
                    .trendingScore(85.0)
                    .status(PostStatus.ACTIVE)
                    .createdAt(Instant.now().minusSeconds(7200))
                    .build());
            log.info("Seeded demo social feed posts");
        };
    }
}
