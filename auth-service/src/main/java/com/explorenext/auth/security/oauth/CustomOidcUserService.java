package com.explorenext.auth.security.oauth;

import com.explorenext.auth.dto.oauth.GoogleUserInfo;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.service.OAuthUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomOidcUserService extends OidcUserService {

    private final OAuthUserService oAuthUserService;

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);
        GoogleUserInfo googleUser = GoogleUserInfo.builder()
                .googleId(oidcUser.getSubject())
                .email(oidcUser.getEmail().toLowerCase())
                .fullName(oidcUser.getFullName())
                .profilePictureUrl(oidcUser.getPicture())
                .emailVerified(Boolean.TRUE.equals(oidcUser.getEmailVerified()))
                .build();

        User user = oAuthUserService.resolveGoogleUser(googleUser);
        return new CustomOidcUser(oidcUser, user);
    }
}
