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
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenProvider jwtTokenProvider;
    private final AccessSessionChecker accessSessionChecker;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        String token = resolve(request);
        if (StringUtils.hasText(token)) {
            if (jwtTokenProvider.validate(token)) {
                try {
                    if (!accessSessionChecker.isSessionActive(jwtTokenProvider.getSessionId(token))) {
                        log.debug("JWT session revoked for {}", request.getRequestURI());
                        chain.doFilter(request, response);
                        return;
                    }
                    List<String> roles = jwtTokenProvider.getRoles(token);
                    if (roles == null) {
                        roles = List.of();
                    }
                    var authorities = roles.stream()
                            .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                            .collect(Collectors.toList());
                    var userId = jwtTokenProvider.getUserId(token);
                    var principal = new SecurityUtils.AuthUser(userId, null, roles);
                    var auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(auth);
                    log.debug("JWT authenticated userId={} roles={} path={}", userId, roles, request.getRequestURI());
                } catch (Exception e) {
                    log.warn(
                            "JWT parsed but principal build failed for {}: {} — {}",
                            request.getRequestURI(),
                            e.getClass().getSimpleName(),
                            e.getMessage());
                    SecurityContextHolder.clearContext();
                }
            } else {
                log.debug("JWT rejected for {} (see JwtTokenProvider warn logs above)", request.getRequestURI());
            }
        }
        chain.doFilter(request, response);
    }

    private String resolve(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }
}
