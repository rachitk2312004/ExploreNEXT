package com.explorenext.auth.security.oauth;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.service.GoogleOAuthService;
import com.explorenext.auth.service.OAuthAuthorizationCodeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final GoogleOAuthService googleOAuthService;
    private final AppProperties appProperties;
    private final OAuthAuthorizationCodeService authorizationCodeService;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        User user = extractUser(authentication);
        AuthResponse tokens = googleOAuthService.authenticateWebUser(user, request);
        String code = authorizationCodeService.store(tokens);

        String redirectPath = user.isProfileCompleted()
                ? "/dashboard"
                : "/profile/complete";

        // Only a short-lived one-time code is placed in the redirect URL — never JWTs.
        String targetUrl = UriComponentsBuilder
                .fromUriString(appProperties.getFrontendUrl() + appProperties.getOauth().getSuccessRedirectPath())
                .queryParam("code", code)
                .queryParam("redirect", redirectPath)
                .build()
                .encode()
                .toUriString();

        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }

    private User extractUser(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (principal instanceof CustomOidcUser oidcUser) {
            return oidcUser.getUser();
        }
        if (principal instanceof CustomOAuth2User oauth2User) {
            return oauth2User.getUser();
        }
        throw new IllegalStateException("Unexpected OAuth2 principal type: " + principal.getClass());
    }
}
