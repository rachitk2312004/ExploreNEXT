package com.explorenext.social;

import com.explorenext.social.repository.mongo.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SocialServiceApplicationTests {

    @MockBean
    private PostRepository postRepository;
    @MockBean
    private CommentRepository commentRepository;
    @MockBean
    private LikeRepository likeRepository;
    @MockBean
    private SaveRepository saveRepository;
    @MockBean
    private ShareRepository shareRepository;
    @MockBean
    private NotificationRepository notificationRepository;
    @MockBean
    private ActivityFeedRepository activityFeedRepository;
    @MockBean
    private SaveCollectionRepository saveCollectionRepository;
    @MockBean
    private SimpMessagingTemplate simpMessagingTemplate;

    @Test
    void contextLoads() {}
}
