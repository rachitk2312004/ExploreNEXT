package com.explorenext.trip.security;

import com.explorenext.trip.config.AppProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

/**
 * Fails fast when JWT is misconfigured — the most common cause of valid tokens
 * being rejected with 401 across microservices is a secret mismatch or missing env.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtStartupValidator {

    private static final String DEV_PLACEHOLDER =
            "dev-secret-change-in-production-minimum-32-characters";

    private final AppProperties appProperties;

    @EventListener(ApplicationReadyEvent.class)
    public void validateJwtSecret() {
        String secret = appProperties.getJwt().getSecret();
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException(
                    "app.jwt.secret is empty. Set JWT_SECRET in trip-service/.env and run with "
                            + "spring.config.import (dev profile) or: set -a && source .env && set +a");
        }
        if (DEV_PLACEHOLDER.equals(secret)) {
            log.error(
                    "JWT_SECRET is using the dev placeholder — tokens from auth-service will NOT verify. "
                            + "Copy JWT_SECRET from auth-service/.env into trip-service/.env (must match exactly).");
            throw new IllegalStateException(
                    "JWT_SECRET mismatch: trip-service is using the dev placeholder, not auth-service secret");
        }
        boolean looksBase64 = secret.matches("^[A-Za-z0-9+/]+=*$") && secret.length() >= 32;
        log.info(
                "JWT secret loaded (length={}, base64-shaped={}). Must match auth-service JWT_SECRET exactly.",
                secret.length(),
                looksBase64);

        // Round-trip: sign + verify with the same key derivation as auth-service
        try {
            SecretKey key = signingKey(secret);
            String probe = Jwts.builder()
                    .subject("00000000-0000-0000-0000-000000000001")
                    .claim("roles", List.of("USER"))
                    .issuedAt(Date.from(Instant.now()))
                    .expiration(Date.from(Instant.now().plusSeconds(60)))
                    .signWith(key)
                    .compact();
            Jwts.parser().verifyWith(key).build().parseSignedClaims(probe);
            log.info("JWT self-test passed — trip-service can verify tokens signed with this secret");
        } catch (Exception e) {
            throw new IllegalStateException("JWT self-test failed: " + e.getMessage(), e);
        }
    }

    private static SecretKey signingKey(String secret) {
        secret = secret.trim();
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret);
        } catch (IllegalArgumentException e) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
