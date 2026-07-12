package com.explorenext.trip.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class PremiumEntitlementFilter extends OncePerRequestFilter {

    private final PremiumEntitlementClient entitlementClient;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && SecurityUtils.hasRole("SUBSCRIBED_USER")) {
            UUID userId = SecurityUtils.currentUserId();
            if (!entitlementClient.isPremiumEntitled(userId)) {
                var filtered = auth.getAuthorities().stream()
                        .filter(a -> !"ROLE_SUBSCRIBED_USER".equals(a.getAuthority()))
                        .map(a -> new SimpleGrantedAuthority(a.getAuthority()))
                        .collect(Collectors.toList());
                var principal = auth.getPrincipal();
                var newAuth = new UsernamePasswordAuthenticationToken(principal, null, filtered);
                SecurityContextHolder.getContext().setAuthentication(newAuth);
                log.debug("premium_entitlement=stale_role_stripped userId={}", userId);
            }
        }
        filterChain.doFilter(request, response);
    }
}
