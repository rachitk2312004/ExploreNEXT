package com.explorenext.booking.config;

import com.explorenext.booking.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(cors()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/actuator/health", "/swagger-ui/**", "/api-docs/**", "/v3/api-docs/**", "/ws/**").permitAll()
                        // Partner inventory list must be declared before public GET /{id} (otherwise "mine" is treated as an id)
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventories/mine").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventories/search").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventories/{id:[0-9a-fA-F\\-]{36}}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/bookings/*/eligibility").permitAll()
                        // Public hotel discovery (search, detail, quote, amenities, review list)
                        .requestMatchers(HttpMethod.GET, "/api/v1/hotels/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/hotels/quote").permitAll()
                        // Public hostel discovery (search, detail, quote, amenities, review list)
                        .requestMatchers(HttpMethod.GET, "/api/v1/hostels/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/hostels/quote").permitAll()
                        // Public house/homestay discovery (search, detail, quote, amenities, review list)
                        .requestMatchers(HttpMethod.GET, "/api/v1/houses/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/houses/quote").permitAll()
                        // Public taxi discovery (search, detail, fare estimate, review list)
                        .requestMatchers(HttpMethod.GET, "/api/v1/taxis/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/taxis/fare-estimate").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/partner/**").hasRole("PARTNER")
                        // Guest hotel bookings + review creation
                        .requestMatchers("/api/v1/hotel-bookings/**").authenticated()
                        .requestMatchers("/api/v1/hotel-reviews/**").authenticated()
                        // Guest hostel bookings + review creation
                        .requestMatchers("/api/v1/hostel-bookings/**").authenticated()
                        .requestMatchers("/api/v1/hostel-reviews/**").authenticated()
                        // Guest house bookings + review creation
                        .requestMatchers("/api/v1/house-bookings/**").authenticated()
                        .requestMatchers("/api/v1/house-reviews/**").authenticated()
                        // Guest taxi bookings + review creation
                        .requestMatchers("/api/v1/taxi-bookings/**").authenticated()
                        .requestMatchers("/api/v1/taxi-reviews/**").authenticated()
                        .requestMatchers("/api/v1/bookings/**").authenticated()
                        // Reusable platform modules (owner/guest surfaces)
                        .requestMatchers("/api/v1/documents/**").authenticated()
                        .requestMatchers("/api/v1/refunds/**").authenticated()
                        .requestMatchers("/api/v1/notifications/**").authenticated()
                        .requestMatchers("/api/v1/messages/**").authenticated()
                        // Partner onboarding: any logged-in user with a booking-service partner row
                        // (JWT may still be USER until auth assigns PARTNER role)
                        .requestMatchers("/api/v1/partners/**").authenticated()
                        .requestMatchers("/api/v1/inventories/**").authenticated()
                        .requestMatchers("/api/v1/analytics/**").authenticated()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource cors() {
        var c = new CorsConfiguration();
        c.setAllowedOriginPatterns(List.of("*"));
        c.setAllowedMethods(List.of("*"));
        c.setAllowedHeaders(List.of("*"));
        c.setAllowCredentials(true);
        var s = new UrlBasedCorsConfigurationSource();
        s.registerCorsConfiguration("/**", c);
        return s;
    }
}
