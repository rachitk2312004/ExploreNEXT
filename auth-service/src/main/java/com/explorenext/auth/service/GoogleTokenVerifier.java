package com.explorenext.auth.service;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.oauth.GoogleUserInfo;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Verifies Google ID tokens server-side — never trust client tokens without this step.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleTokenVerifier {

    private final AppProperties appProperties;

    public GoogleUserInfo verifyIdToken(String idTokenString) {
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(resolveAudiences())
                    .build();

            GoogleIdToken idToken = verifier.verify(idTokenString);
            if (idToken == null) {
                throw new AuthException("Invalid Google ID token", ErrorCode.TOKEN_INVALID, HttpStatus.UNAUTHORIZED);
            }

            GoogleIdToken.Payload payload = idToken.getPayload();
            String email = payload.getEmail();
            if (email == null || email.isBlank()) {
                throw new AuthException("Google account email is required", ErrorCode.AUTHENTICATION_ERROR, HttpStatus.BAD_REQUEST);
            }

            return GoogleUserInfo.builder()
                    .googleId(payload.getSubject())
                    .email(email.toLowerCase())
                    .fullName((String) payload.get("name"))
                    .profilePictureUrl((String) payload.get("picture"))
                    .emailVerified(Boolean.TRUE.equals(payload.getEmailVerified()))
                    .build();
        } catch (AuthException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Google ID token verification failed: {}", e.getMessage());
            throw new AuthException("Failed to verify Google ID token", ErrorCode.TOKEN_INVALID, HttpStatus.UNAUTHORIZED);
        }
    }

    private List<String> resolveAudiences() {
        List<String> audiences = new ArrayList<>();
        AppProperties.GoogleProperties google = appProperties.getGoogle();
        if (google.getClientId() != null && !google.getClientId().isBlank()) {
            audiences.add(google.getClientId());
        }
        if (google.getClientIds() != null) {
            audiences.addAll(google.getClientIds());
        }
        if (audiences.isEmpty()) {
            throw new AuthException("Google OAuth is not configured", ErrorCode.INTERNAL_ERROR, HttpStatus.SERVICE_UNAVAILABLE);
        }
        return Collections.unmodifiableList(audiences);
    }
}
