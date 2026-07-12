package com.explorenext.trip.security;

import com.explorenext.trip.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Live Premium entitlement check against auth-service (cached, fail-closed).
 * Stale JWT {@code SUBSCRIBED_USER} roles are stripped by {@link PremiumEntitlementFilter}.
 *
 * <p>Fail-closed rule: when the entitlement cache has expired (or is missing) and auth-service
 * is unavailable or returns an unexpected payload, this client returns {@code false}. An expired
 * positive cache entry is never reused after a failed revalidation.
 */
@Slf4j
@Component
public class PremiumEntitlementClient {

    private final String serviceKey;
    private final long cacheTtlMs;
    private final boolean enabled;
    private final ConcurrentHashMap<UUID, CacheEntry> cache = new ConcurrentHashMap<>();
    private final Function<UUID, Boolean> remoteCheck;

    @Autowired
    public PremiumEntitlementClient(AppProperties props) {
        AppProperties.AuthServiceProperties auth = props.getAuthService();
        this.enabled = auth.isEntitlementCheckEnabled();
        this.cacheTtlMs = auth.getEntitlementCacheTtlSeconds() * 1000L;
        this.serviceKey = props.getInternalServiceKey();
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(3));
        RestClient restClient = RestClient.builder().baseUrl(auth.getBaseUrl()).requestFactory(factory).build();
        this.remoteCheck = userId -> fetchEntitlement(restClient, userId);
    }

    private PremiumEntitlementClient(boolean enabled, long cacheTtlMs, Function<UUID, Boolean> remoteCheck) {
        this.enabled = enabled;
        this.cacheTtlMs = cacheTtlMs;
        this.serviceKey = "test";
        this.remoteCheck = remoteCheck;
    }

    /** Test-only factory — not a Spring bean constructor. */
    public static PremiumEntitlementClient forTesting(
            boolean enabled, long cacheTtlMs, Function<UUID, Boolean> remoteCheck) {
        return new PremiumEntitlementClient(enabled, cacheTtlMs, remoteCheck);
    }

    public boolean isPremiumEntitled(UUID userId) {
        if (!enabled) {
            return true;
        }
        long now = System.currentTimeMillis();
        CacheEntry cached = cache.get(userId);
        if (cached != null && cached.expiresAtMs > now) {
            return cached.entitled;
        }
        cache.remove(userId);
        boolean entitled = false;
        try {
            Boolean remote = remoteCheck.apply(userId);
            entitled = Boolean.TRUE.equals(remote);
        } catch (Exception ex) {
            log.warn("premium_entitlement_check=failed userId={} error={}", userId, ex.getMessage());
            entitled = false;
        }
        cache.put(userId, new CacheEntry(entitled, now + cacheTtlMs));
        if (!entitled) {
            log.debug("premium_entitlement_check=denied userId={} (fail-closed or not entitled)", userId);
        }
        return entitled;
    }

    void putCache(UUID userId, boolean entitled, long expiresAtMs) {
        cache.put(userId, new CacheEntry(entitled, expiresAtMs));
    }

    CacheEntry getCache(UUID userId) {
        return cache.get(userId);
    }

    @SuppressWarnings("unchecked")
    private boolean fetchEntitlement(RestClient restClient, UUID userId) {
        Map<String, Object> body = restClient.get()
                .uri("/api/v1/internal/users/{id}/premium-entitlement", userId)
                .header("X-Service-Key", serviceKey)
                .retrieve()
                .body(Map.class);
        if (body == null || body.get("data") == null) {
            return false;
        }
        Object data = body.get("data");
        if (data instanceof Map<?, ?> map) {
            return Boolean.TRUE.equals(map.get("premiumEntitled"));
        }
        return false;
    }

    record CacheEntry(boolean entitled, long expiresAtMs) {}
}
