package com.explorenext.notification;

import com.explorenext.notification.dto.request.DeviceRegisterRequest;
import com.explorenext.notification.dto.response.DeviceTokenResponse;
import com.explorenext.notification.entity.DeviceToken;
import com.explorenext.notification.exception.NotificationException;
import com.explorenext.notification.push.ExpoPushClient;
import com.explorenext.notification.repository.DeviceTokenRepository;
import com.explorenext.notification.service.DeviceTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DeviceRegistrationTest {

    @Autowired DeviceTokenService deviceTokenService;
    @Autowired DeviceTokenRepository deviceTokenRepository;
    @Autowired MockMvc mockMvc;
    @MockBean ExpoPushClient expoPushClient;

    @Test
    void duplicateDevice_updatesToken() {
        UUID userId = UUID.randomUUID();
        DeviceRegisterRequest req = new DeviceRegisterRequest();
        req.setPlatform("ios");
        req.setDeviceId("device-1");
        req.setExpoPushToken("ExponentPushToken[aaaa]");
        DeviceTokenResponse first = deviceTokenService.register(userId, req);

        req.setExpoPushToken("ExponentPushToken[bbbb]");
        DeviceTokenResponse second = deviceTokenService.register(userId, req);

        assertEquals(first.getId(), second.getId());
        assertEquals("ExponentPushToken[bbbb]", second.getExpoPushToken());
        assertEquals(1, deviceTokenRepository.findByUserIdAndDeletedFalse(userId).size());
    }

    @Test
    void cannotUnregisterAnotherUsersDevice() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();

        DeviceRegisterRequest req = new DeviceRegisterRequest();
        req.setPlatform("android");
        req.setDeviceId("shared-device");
        req.setExpoPushToken("ExpoPushToken[cccc]");
        deviceTokenService.register(owner, req);

        mockMvc.perform(delete("/api/v1/devices/shared-device")
                        .header("Authorization", "Bearer " + TestJwtFactory.tokenFor(attacker)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errors.code").value("FORBIDDEN"));

        NotificationException ex = assertThrows(NotificationException.class,
                () -> deviceTokenService.unregister(attacker, "shared-device"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());

        DeviceToken stillThere = deviceTokenRepository.findByUserIdAndDeviceIdAndDeletedFalse(owner, "shared-device")
                .orElseThrow();
        assertFalse(stillThere.isDeleted());
    }
}
