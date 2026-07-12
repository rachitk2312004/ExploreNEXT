package com.explorenext.auth.ratelimit;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    @Mock ObjectProvider<StringRedisTemplate> redisProvider;
    @Mock Environment environment;
    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> valueOps;

    private AppProperties appProperties;
    private RateLimitService service;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getRateLimit().setFailClosed(false);
        lenient().when(environment.getActiveProfiles()).thenReturn(new String[]{"test"});
        service = new RateLimitService(redisProvider, environment, appProperties);
    }

    @Test
    void allowsUntilLimitThenDenies() {
        when(redisProvider.getIfAvailable()).thenReturn(null);

        assertThat(service.check("login:ip", "1.2.3.4", 2, 60).allowed()).isTrue();
        assertThat(service.check("login:ip", "1.2.3.4", 2, 60).allowed()).isTrue();
        RateLimitService.RateLimitDecision denied = service.check("login:ip", "1.2.3.4", 2, 60);
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.retryAfterSeconds()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void hashIdentity_isStableAndNotPlaintext() {
        String hash = service.hashIdentity("User@Example.com");
        assertThat(hash).isEqualTo(service.hashIdentity("user@example.com"));
        assertThat(hash).doesNotContain("user");
        assertThat(hash).hasSize(64);
    }

    @Test
    void redisIncrement_sharedAcrossLogicalInstances() {
        when(redisProvider.getIfAvailable()).thenReturn(redis);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment(anyString())).thenReturn(1L, 2L, 3L);
        when(redis.getExpire(anyString())).thenReturn(55L);

        RateLimitService instanceA = new RateLimitService(redisProvider, environment, appProperties);
        RateLimitService instanceB = new RateLimitService(redisProvider, environment, appProperties);

        assertThat(instanceA.check("login:ip", "9.9.9.9", 2, 60).allowed()).isTrue();
        assertThat(instanceB.check("login:ip", "9.9.9.9", 2, 60).allowed()).isTrue();
        assertThat(instanceA.check("login:ip", "9.9.9.9", 2, 60).allowed()).isFalse();

        verify(redis).expire(eq(RateLimitService.KEY_PREFIX + "login:ip:9.9.9.9"), eq(Duration.ofSeconds(60)));
    }

    @Test
    void redisFailure_failClosedInProd() {
        appProperties.getRateLimit().setFailClosed(null);
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});
        when(redisProvider.getIfAvailable()).thenReturn(redis);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment(anyString())).thenThrow(new RuntimeException("redis down"));

        RateLimitService prodService = new RateLimitService(redisProvider, environment, appProperties);
        assertThatThrownBy(() -> prodService.check("login:ip", "1.1.1.1", 5, 60))
                .isInstanceOf(AuthException.class)
                .satisfies(ex -> {
                    AuthException ae = (AuthException) ex;
                    assertThat(ae.getErrorCode()).isEqualTo(ErrorCode.SERVICE_UNAVAILABLE);
                    assertThat(ae.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                });
    }

    @Test
    void redisFailure_failOpenOutsideProd() {
        when(redisProvider.getIfAvailable()).thenReturn(redis);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment(anyString())).thenThrow(new RuntimeException("redis down"));

        RateLimitService.RateLimitDecision decision = service.check("login:ip", "1.1.1.1", 5, 60);
        assertThat(decision.allowed()).isTrue();
    }

    @Test
    void redisMissing_failClosedInProd() {
        appProperties.getRateLimit().setFailClosed(null);
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});
        when(redisProvider.getIfAvailable()).thenReturn(null);

        RateLimitService prodService = new RateLimitService(redisProvider, environment, appProperties);
        assertThatThrownBy(() -> prodService.check("login:ip", "1.1.1.1", 5, 60))
                .isInstanceOf(AuthException.class)
                .satisfies(ex -> assertThat(((AuthException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.SERVICE_UNAVAILABLE));
        verify(redis, never()).opsForValue();
    }
}
