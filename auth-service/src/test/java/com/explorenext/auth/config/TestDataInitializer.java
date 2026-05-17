package com.explorenext.auth.config;

import com.explorenext.auth.entity.Role;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@Profile("test")
public class TestDataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;

    public TestDataInitializer(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    public void run(String... args) {
        for (RoleName roleName : RoleName.values()) {
            if (roleRepository.findByNameAndDeletedFalse(roleName).isEmpty()) {
                Role role = Role.builder().name(roleName).description(roleName.name()).build();
                role.setCreatedAt(Instant.now());
                role.setUpdatedAt(Instant.now());
                roleRepository.save(role);
            }
        }
    }
}
