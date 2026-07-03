package com.explorenext.auth.security;

import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.PartnerStatus;
import com.explorenext.auth.enums.RoleName;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Getter
public class UserPrincipal implements UserDetails {

    private final UUID id;
    private final String email;
    private final String password;
    private final boolean active;
    private final boolean emailVerified;
    private final boolean profileCompleted;
    private final Collection<? extends GrantedAuthority> authorities;
    /** Null until the user has an approved booking-service partner profile. */
    private final UUID bookingPartnerId;
    private final PartnerStatus bookingPartnerStatus;

    public UserPrincipal(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.password = user.getPasswordHash() != null ? user.getPasswordHash() : "";
        this.active = user.isActive();
        this.emailVerified = user.isEmailVerified();
        this.profileCompleted = user.isProfileCompleted();
        this.authorities = user.getUserRoles().stream()
                .map(ur -> new SimpleGrantedAuthority("ROLE_" + ur.getRole().getName().name()))
                .collect(Collectors.toSet());
        this.bookingPartnerId = user.getBookingPartnerId();
        this.bookingPartnerStatus = user.getBookingPartnerStatus();
    }

    public Set<RoleName> getRoles() {
        return authorities.stream()
                .map(a -> RoleName.valueOf(a.getAuthority().replace("ROLE_", "")))
                .collect(Collectors.toSet());
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active && emailVerified;
    }
}
