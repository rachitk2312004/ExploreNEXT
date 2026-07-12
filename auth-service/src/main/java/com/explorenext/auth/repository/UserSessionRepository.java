package com.explorenext.auth.repository;

import com.explorenext.auth.entity.User;
import com.explorenext.auth.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

    Optional<UserSession> findBySessionIdAndActiveTrueAndDeletedFalse(String sessionId);

    List<UserSession> findByUserAndActiveTrueAndDeletedFalse(User user);

    @Modifying
    @Query("UPDATE UserSession s SET s.active = false WHERE s.user = :user AND s.active = true")
    void deactivateAllByUser(User user);

    @Modifying
    @Query("UPDATE UserSession s SET s.active = false WHERE s.sessionId = :sessionId AND s.active = true")
    void deactivateBySessionId(String sessionId);
}
