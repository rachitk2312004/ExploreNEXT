package com.explorenext.trip.security;

import com.explorenext.trip.config.AppProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenProviderTest {

    private static final String SECRET = "gJhtnBIe+prcgMAeoL9IDGAYJJvoHg3xiF0EaGX2DKE=";

    @Test
    void validatesTokenSignedWithSameSecret() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret(SECRET);
        JwtTokenProvider provider = new JwtTokenProvider(props);
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET));

        String token = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("roles", List.of("USER"))
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(key)
                .compact();

        assertTrue(provider.validate(token));
    }
}
