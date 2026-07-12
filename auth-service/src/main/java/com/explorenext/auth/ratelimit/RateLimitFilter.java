package com.explorenext.auth.ratelimit;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.dto.response.ApiResponse;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.security.ClientIpResolver;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Distributed rate limiting for abuse-sensitive auth endpoints.
 * Does not reveal whether an account exists; account keys are hashed.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final AppProperties appProperties;
    private final ClientIpResolver clientIpResolver;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!appProperties.getRateLimit().isEnabled()) {
            return true;
        }
        return resolvePolicy(request.getMethod(), request.getRequestURI()) == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Policy policy = resolvePolicy(request.getMethod(), request.getRequestURI());
        if (policy == null) {
            filterChain.doFilter(request, response);
            return;
        }

        HttpServletRequest effective = request;
        String accountRaw = null;
        if ("POST".equalsIgnoreCase(request.getMethod())
                && request.getContentType() != null
                && request.getContentType().toLowerCase(Locale.ROOT).contains("application/json")) {
            CachedBodyHttpServletRequest cached = new CachedBodyHttpServletRequest(request);
            effective = cached;
            accountRaw = extractJsonField(cached.getCachedBody(), policy.accountJsonField());
        }
        if (accountRaw == null && policy.accountQueryParam() != null) {
            accountRaw = request.getParameter(policy.accountQueryParam());
        }

        String ip = clientIpResolver.resolve(effective);
        AppProperties.EndpointLimits limits = policy.limits();

        try {
            RateLimitService.RateLimitDecision ipDecision = rateLimitService.check(
                    policy.bucket() + ":ip", ip, limits.getIpLimit(), limits.getWindowSeconds());
            if (!ipDecision.allowed()) {
                writeLimited(response, ipDecision.retryAfterSeconds());
                return;
            }

            if (limits.getAccountLimit() > 0 && accountRaw != null && !accountRaw.isBlank()) {
                String hashed = rateLimitService.hashIdentity(accountRaw);
                RateLimitService.RateLimitDecision accountDecision = rateLimitService.check(
                        policy.bucket() + ":acct", hashed, limits.getAccountLimit(), limits.getWindowSeconds());
                if (!accountDecision.allowed()) {
                    writeLimited(response, accountDecision.retryAfterSeconds());
                    return;
                }
            }
        } catch (AuthException ex) {
            writeAuthException(response, ex);
            return;
        }

        filterChain.doFilter(effective, response);
    }

    private Policy resolvePolicy(String method, String uri) {
        if (method == null || uri == null) {
            return null;
        }
        String path = uri;
        int q = path.indexOf('?');
        if (q >= 0) {
            path = path.substring(0, q);
        }
        AppProperties.RateLimitProperties rl = appProperties.getRateLimit();
        if ("POST".equalsIgnoreCase(method)) {
            if (path.endsWith("/api/v1/auth/login")) {
                return new Policy("login", "email", null, rl.getLogin());
            }
            if (path.endsWith("/api/v1/auth/register")) {
                return new Policy("register", "email", null, rl.getRegister());
            }
            if (path.endsWith("/api/v1/auth/verify-email")) {
                return new Policy("verify-email", "email", null, rl.getVerifyEmail());
            }
            if (path.endsWith("/api/v1/auth/resend-verification")) {
                return new Policy("resend-verification", null, "email", rl.getResendVerification());
            }
            if (path.endsWith("/api/v1/auth/forgot-password")) {
                return new Policy("forgot-password", "email", null, rl.getForgotPassword());
            }
            if (path.endsWith("/api/v1/auth/reset-password")) {
                return new Policy("reset-password", null, null, rl.getResetPassword());
            }
            if (path.endsWith("/api/v1/auth/oauth/exchange")) {
                return new Policy("oauth-exchange", "code", null, rl.getOauthExchange());
            }
            if (path.endsWith("/api/v1/auth/oauth/google") || path.endsWith("/auth/oauth/google")) {
                return new Policy("oauth-google", null, null, rl.getOauthGoogle());
            }
            if (path.endsWith("/api/v1/auth/refresh")) {
                return new Policy("refresh", null, null, rl.getRefresh());
            }
        }
        return null;
    }

    private String extractJsonField(byte[] body, String field) {
        if (field == null || body == null || body.length == 0) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(body);
            JsonNode value = node.get(field);
            return value != null && value.isTextual() ? value.asText() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void writeLimited(HttpServletResponse response, long retryAfterSeconds) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("code", ErrorCode.RATE_LIMITED.name());
        errors.put("retryAfterSeconds", String.valueOf(retryAfterSeconds));
        byte[] json = objectMapper.writeValueAsBytes(
                ApiResponse.error("Too many requests. Please try again later.", errors));
        response.getOutputStream().write(json);
    }

    private void writeAuthException(HttpServletResponse response, AuthException ex) throws IOException {
        response.setStatus(ex.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Map<String, String> errors = Map.of("code", ex.getErrorCode().name());
        byte[] json = objectMapper.writeValueAsBytes(ApiResponse.error(ex.getMessage(), errors));
        response.getOutputStream().write(json);
    }

    private record Policy(
            String bucket,
            String accountJsonField,
            String accountQueryParam,
            AppProperties.EndpointLimits limits) {}
}
