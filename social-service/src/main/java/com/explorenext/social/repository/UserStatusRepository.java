package com.explorenext.social.repository;

import com.explorenext.social.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserStatusRepository extends JpaRepository<UserStatus, UUID> {
    Optional<UserStatus> findByUserIdAndDeletedFalse(UUID userId);
}
