package com.explorenext.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GoogleIdTokenRequest {

    @NotBlank(message = "Google ID token is required")
    private String idToken;

    private boolean rememberMe = false;
}
