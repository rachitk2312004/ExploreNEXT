package com.explorenext.auth.config;

import com.explorenext.auth.entity.Role;
import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserProfile;
import com.explorenext.auth.entity.UserRole;
import com.explorenext.auth.enums.AuthProvider;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.repository.RoleRepository;
import com.explorenext.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Set;

/**
 * Optional first-admin bootstrap driven by environment variables.
 * Disabled by default. Never seeds a hardcoded password.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Set<String> FORBIDDEN_PASSWORDS = Set.of(
            "admin@123", "admin123", "password", "Password1!", "changeme");

    private final AppProperties appProperties;
    private final Environment environment;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppProperties.AdminBootstrapProperties cfg = appProperties.getAdminBootstrap();
        boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");

        if (cfg == null || !cfg.isEnabled()) {
            if (prod) {
                log.info("Admin bootstrap disabled (set ADMIN_BOOTSTRAP_ENABLED=true with a strong password to create the first admin).");
            }
            return;
        }

        String email = cfg.getEmail() == null ? "" : cfg.getEmail().trim().toLowerCase();
        String password = cfg.getPassword() == null ? "" : cfg.getPassword();

        if (email.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "ADMIN_BOOTSTRAP_ENABLED=true requires ADMIN_BOOTSTRAP_EMAIL and ADMIN_BOOTSTRAP_PASSWORD");
        }
        if (password.length() < 12) {
            throw new IllegalStateException("ADMIN_BOOTSTRAP_PASSWORD must be at least 12 characters");
        }
        if (FORBIDDEN_PASSWORDS.contains(password) || password.toLowerCase().contains("admin@123")) {
            throw new IllegalStateException("ADMIN_BOOTSTRAP_PASSWORD is too weak or matches a known default");
        }

        if (userRepository.findByEmailAndDeletedFalse(email).isPresent()) {
            log.info("Admin bootstrap skipped: user {} already exists", email);
            return;
        }

        Role adminRole = roleRepository.findByNameAndDeletedFalse(RoleName.ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role missing — run Flyway migrations"));
        Role userRole = roleRepository.findByNameAndDeletedFalse(RoleName.USER)
                .orElseThrow(() -> new IllegalStateException("USER role missing — run Flyway migrations"));

        User user = User.builder()
                .fullName(cfg.getFullName() == null || cfg.getFullName().isBlank() ? "Platform Admin" : cfg.getFullName())
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .authProvider(AuthProvider.LOCAL)
                .emailVerified(true)
                .active(true)
                .profileCompleted(true)
                .failedLoginAttempts(0)
                .build();

        user.getUserRoles().add(UserRole.builder().user(user).role(adminRole).build());
        user.getUserRoles().add(UserRole.builder().user(user).role(userRole).build());
        user.setUserProfile(UserProfile.builder().user(user).identityVerified(false).build());
        user.setSubscription(Subscription.builder()
                .user(user)
                .type(SubscriptionType.FREE)
                .status(com.explorenext.auth.enums.SubscriptionStatus.FREE)
                .active(true)
                .startDate(java.time.Instant.now())
                .build());
        userRepository.saveAndFlush(user);

        log.warn("Bootstrapped ADMIN user {}. Disable ADMIN_BOOTSTRAP_ENABLED after first successful login.", email);
    }
}
