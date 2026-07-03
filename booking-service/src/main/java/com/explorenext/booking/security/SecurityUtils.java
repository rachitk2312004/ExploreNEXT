package com.explorenext.booking.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static UUID currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthUser u) {
            return u.id();
        }
        throw new IllegalStateException("Not authenticated");
    }

    public static boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    public static void requireRole(String role) {
        if (!hasRole(role)) {
            throw new com.explorenext.booking.exception.BookingException(
                    "Access denied: " + role + " role required",
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }
    }

    public record AuthUser(UUID id, List<String> roles) {}
}
