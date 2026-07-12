package com.explorenext.social.service;

import com.explorenext.social.document.Notification;
import com.explorenext.social.enums.NotificationType;
import com.explorenext.social.notification.NotificationPublisher;
import com.explorenext.social.repository.mongo.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceOutboxTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private NotificationPublisher notificationPublisher;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(
                notificationRepository,
                new SocialMapper(),
                messagingTemplate,
                notificationPublisher);
    }

    @Test
    void create_enqueuesOutbox_pushesWebSocket_doesNotSaveMongo() {
        UUID userId = UUID.randomUUID();
        String referenceId = "post-42";

        Notification created = notificationService.create(
                userId,
                NotificationType.LIKE,
                "New like",
                "Someone liked your post",
                referenceId);

        assertThat(created.getId()).isEqualTo("social:LIKE:post-42:" + userId);
        assertThat(created.getUserId()).isEqualTo(userId);
        assertThat(created.getType()).isEqualTo(NotificationType.LIKE);

        verify(notificationRepository, never()).save(any());
        verify(messagingTemplate).convertAndSend(
                eq("/topic/notifications/" + userId),
                any(com.explorenext.social.dto.response.NotificationResponse.class));

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(notificationPublisher).publish(
                eq(userId),
                eq("SOCIAL"),
                eq("LIKE"),
                eq("New like"),
                eq("Someone liked your post"),
                eq(referenceId),
                keyCaptor.capture());
        assertThat(keyCaptor.getValue()).isEqualTo("social:LIKE:post-42:" + userId);
    }
}
