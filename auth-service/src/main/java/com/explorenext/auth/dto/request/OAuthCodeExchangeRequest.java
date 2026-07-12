package com.explorenext.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OAuthCodeExchangeRequest {
    @NotBlank
    private String code;
}
