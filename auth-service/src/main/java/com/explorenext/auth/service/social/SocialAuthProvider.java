package com.explorenext.auth.service.social;

import com.explorenext.auth.enums.SocialProvider;

/**
 * Future-ready interface for OAuth social login (Google, Apple, Facebook).
 */
public interface SocialAuthProvider {

    SocialProvider provider();

    SocialUserInfo authenticate(String idToken);

    record SocialUserInfo(String providerUserId, String email, String fullName) {
    }
}
