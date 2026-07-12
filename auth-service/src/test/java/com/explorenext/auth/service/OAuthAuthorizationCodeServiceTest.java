package com.explorenext.auth.service;

import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.exception.AuthException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.env.MockEnvironment;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OAuthAuthorizationCodeServiceTest {

    private OAuthAuthorizationCodeService service;
    private MockEnvironment env;

    @BeforeEach
    void setUp() {
        @SuppressWarnings("unchecked")
        ObjectProvider<StringRedisTemplate> redis = mock(ObjectProvider.class);
        when(redis.getIfAvailable()).thenReturn(null);
        env = new MockEnvironment();
        env.setActiveProfiles("test");
        service = new OAuthAuthorizationCodeService(redis, new ObjectMapper(), env);
    }

    @Test
    void exchangeReturnsTokensAndIsSingleUse() {
        AuthResponse stored = sampleTokens();
        String code = service.store(stored);
        assertFalse(code.isBlank());
        assertFalse(code.contains("access"));

        AuthResponse first = service.exchange(code);
        assertEquals("access-abc", first.getAccessToken());
        assertEquals("refresh-xyz", first.getRefreshToken());

        assertThrows(AuthException.class, () -> service.exchange(code));
    }

    @Test
    void blankCodeRejected() {
        assertThrows(AuthException.class, () -> service.exchange(""));
        assertThrows(AuthException.class, () -> service.exchange(null));
    }

    @Test
    void unknownCodeRejected() {
        assertThrows(AuthException.class, () -> service.exchange("deadbeef"));
    }

    @Test
    void expiredLocalCodeRejected() throws Exception {
        String payload = new ObjectMapper().writeValueAsString(sampleTokens());
        service.putExpiredLocal("expiredcode", payload);
        assertThrows(AuthException.class, () -> service.exchange("expiredcode"));
    }

    @Test
    void prodFailsClosedWhenRedisUnavailable() {
        env.setActiveProfiles("prod");
        @SuppressWarnings("unchecked")
        ObjectProvider<StringRedisTemplate> redis = mock(ObjectProvider.class);
        when(redis.getIfAvailable()).thenReturn(null);
        OAuthAuthorizationCodeService prodService =
                new OAuthAuthorizationCodeService(redis, new ObjectMapper(), env);
        AuthException ex = assertThrows(AuthException.class, () -> prodService.store(sampleTokens()));
        assertEquals(503, ex.getStatus().value());
    }

    @Test
    void redisStoreAndConsumeUsesGetAndDelete() {
        @SuppressWarnings("unchecked")
        ObjectProvider<StringRedisTemplate> redisProvider = mock(ObjectProvider.class);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redisProvider.getIfAvailable()).thenReturn(redis);
        when(redis.opsForValue()).thenReturn(ops);

        OAuthAuthorizationCodeService withRedis =
                new OAuthAuthorizationCodeService(redisProvider, new ObjectMapper(), env);
        String code = withRedis.store(sampleTokens());
        verify(ops).set(eq(OAuthAuthorizationCodeService.PREFIX + code), anyString(), eq(Duration.ofSeconds(60)));

        when(ops.getAndDelete(OAuthAuthorizationCodeService.PREFIX + code))
                .thenReturn("{\"accessToken\":\"access-abc\",\"refreshToken\":\"refresh-xyz\",\"tokenType\":\"Bearer\",\"expiresIn\":900}");
        AuthResponse exchanged = withRedis.exchange(code);
        assertEquals("access-abc", exchanged.getAccessToken());
        verify(ops).getAndDelete(OAuthAuthorizationCodeService.PREFIX + code);
    }

    private static AuthResponse sampleTokens() {
        return AuthResponse.builder()
                .accessToken("access-abc")
                .refreshToken("refresh-xyz")
                .tokenType("Bearer")
                .expiresIn(900)
                .user(UserResponse.builder().email("u@example.com").fullName("U").build())
                .build();
    }
}
