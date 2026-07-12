package com.explorenext.notification;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import com.explorenext.notification.push.ExpoPushClient;

@SpringBootTest
@ActiveProfiles("test")
class NotificationServiceApplicationTests {
    @MockBean ExpoPushClient expoPushClient;

    @Test
    void contextLoads() {
    }
}
