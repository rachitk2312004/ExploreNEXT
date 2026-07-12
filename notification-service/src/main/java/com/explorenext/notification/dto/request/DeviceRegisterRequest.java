package com.explorenext.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeviceRegisterRequest {
    @NotBlank
    private String platform;
    @NotBlank
    private String deviceId;
    @NotBlank
    private String expoPushToken;
    private String appVersion;
    private String timezone;
}
