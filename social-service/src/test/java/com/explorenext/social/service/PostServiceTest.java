package com.explorenext.social.service;

import com.explorenext.social.config.AppProperties;
import com.explorenext.social.document.Post;
import com.explorenext.social.dto.request.CreatePostRequest;
import com.explorenext.social.enums.PostStatus;
import com.explorenext.social.exception.SocialException;
import com.explorenext.social.repository.mongo.ActivityFeedRepository;
import com.explorenext.social.repository.mongo.PostRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private PostRepository postRepository;
    @Mock
    private ActivityFeedRepository activityFeedRepository;
    @Mock
    private CloudinaryMediaService cloudinaryMediaService;
    @Mock
    private UserStatusGuard userStatusGuard;

    private PostService postService;
    private FeedRankingService feedRankingService;
    private SocialMapper mapper;

    @BeforeEach
    void setUp() {
        feedRankingService = new FeedRankingService();
        mapper = new SocialMapper();
        AppProperties props = new AppProperties();
        props.getFeed().setPageSizeDefault(20);
        postService = new PostService(postRepository, activityFeedRepository, cloudinaryMediaService,
                feedRankingService, mapper, props, userStatusGuard);
    }

    @Test
    void create_persistsPostWithMedia() {
        UUID userId = UUID.randomUUID();
        CreatePostRequest request = new CreatePostRequest();
        request.setAuthorName("Alice");
        request.setCaption("Hello Goa");
        when(cloudinaryMediaService.uploadPostMedia(eq(userId), any())).thenReturn(List.of());
        when(postRepository.save(any(Post.class))).thenAnswer(inv -> {
            Post p = inv.getArgument(0);
            p.setId("post-1");
            return p;
        });
        var response = postService.create(userId, request, List.of());
        assertThat(response.getCaption()).isEqualTo("Hello Goa");
        verify(activityFeedRepository).save(any());
    }

    @Test
    void delete_whenNotOwnerAndNotAdmin_throwsForbidden() {
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        Post post = Post.builder().id("p1").userId(owner).status(PostStatus.ACTIVE).createdAt(Instant.now()).build();
        when(postRepository.findByIdAndStatus("p1", PostStatus.ACTIVE)).thenReturn(Optional.of(post));
        assertThatThrownBy(() -> postService.delete("p1", other, false))
                .isInstanceOf(SocialException.class);
    }
}
