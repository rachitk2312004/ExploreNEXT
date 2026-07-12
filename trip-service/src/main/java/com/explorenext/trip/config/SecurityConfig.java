package com.explorenext.trip.config;

import com.explorenext.trip.security.JwtAuthenticationFilter;
import com.explorenext.trip.security.PremiumEntitlementFilter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtFilter;
    private final PremiumEntitlementFilter premiumEntitlementFilter;

    @Value("${app.cors.allowed-origins:}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .anonymous(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(cors()))
                // Spring Security 6.2+: JWT filter must persist context for authorization
                .securityContext(sc -> sc.requireExplicitSave(false))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        // Return 401 (not Spring's default 403) when the token is missing or expired
                        .authenticationEntryPoint((req, res, ex) -> {
                            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            res.setContentType("application/json;charset=UTF-8");
                            res.getWriter().write(
                                    "{\"status\":\"error\",\"message\":\"Authentication required\",\"data\":null}");
                        }))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info", "/actuator/prometheus", "/swagger-ui/**", "/api-docs/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/trips/shared/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/planner/shared/**").permitAll()
                        .requestMatchers("/api/v1/trips/*/emergency").hasRole("SUBSCRIBED_USER")
                        .requestMatchers("/api/v1/admin/ai/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/partner/ai/**").hasRole("PARTNER")
                        .requestMatchers("/api/v1/planner/**").hasRole("SUBSCRIBED_USER")
                        .anyRequest().authenticated())
                .headers(h -> h
                        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'"))
                        .frameOptions(f -> f.deny()))
                .addFilterBefore(jwtFilter, AuthorizationFilter.class)
                .addFilterAfter(premiumEntitlementFilter, JwtAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource cors() {
        var c = new CorsConfiguration();
        if (allowedOrigins == null || allowedOrigins.isBlank() || "*".equals(allowedOrigins.trim())) {
            // Dev fallback: reflect any origin, but WITHOUT credentials (safe with Bearer-token auth).
            c.setAllowedOriginPatterns(List.of("*"));
            c.setAllowCredentials(false);
        } else {
            c.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                    .map(String::trim).filter(o -> !o.isBlank()).toList());
            c.setAllowCredentials(true);
        }
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("*"));
        var s = new UrlBasedCorsConfigurationSource();
        s.registerCorsConfiguration("/**", c);
        return s;
    }
}
