package com.explorenext.auth.repository;

import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    Optional<UserProfile> findByUserAndDeletedFalse(User user);
}
