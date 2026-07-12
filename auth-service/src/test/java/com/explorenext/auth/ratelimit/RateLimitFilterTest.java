package com.explorenext.auth.ratelimit;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.security.ClientIpResolver;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitFilterTest {

    @Mock ObjectProvider<StringRedisTemplate> redisProvider;
    @Mock Environment environment;

    private AppProperties appProperties;
    private RateLimitService rateLimitService;
    private RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getRateLimit().setFailClosed(false);
        appProperties.getRateLimit().getLogin().setIpLimit(2);
        appProperties.getRateLimit().getLogin().setAccountLimit(2);
        appProperties.getRateLimit().getLogin().setWindowSeconds(60);
        lenient().when(environment.getActiveProfiles()).thenReturn(new String[]{"test"});
        lenient().when(redisProvider.getIfAvailable()).thenReturn(null);
        rateLimitService = new RateLimitService(redisProvider, environment, appProperties);
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        filter = new RateLimitFilter(
                rateLimitService,
                appProperties,
                new ClientIpResolver(appProperties),
                mapper);
    }

    @Test
    void returns429WithRetryAfterWhenExceeded() throws Exception {
        MockHttpServletRequest request = loginRequest("user@example.com");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(200);

        response = new MockHttpServletResponse();
        filter.doFilter(loginRequest("user@example.com"), response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(200);

        response = new MockHttpServletResponse();
        filter.doFilter(loginRequest("user@example.com"), response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isNotBlank();
        assertThat(response.getContentAsString()).contains("RATE_LIMITED");
        assertThat(response.getContentAsString()).contains("retryAfterSeconds");
        assertThat(response.getContentAsString()).doesNotContain("user@example.com");
    }

    @Test
    void doesNotFilterUnrelatedPaths() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(200);
    }

    private static MockHttpServletRequest loginRequest(String email) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setRemoteAddr("192.0.2.10");
        request.setContentType("application/json");
        request.setContent(("{\"email\":\"" + email + "\",\"password\":\"secret\"}").getBytes());
        return request;
    }
}
