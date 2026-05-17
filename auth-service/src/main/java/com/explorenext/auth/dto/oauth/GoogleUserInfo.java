package com.explorenext.auth.dto.oauth;

import lombok.Builder;

@Builder
public record GoogleUserInfo(
        String googleId,
        String email,
        String fullName,
        String profilePictureUrl,
        boolean emailVerified
) {
}
