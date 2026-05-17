package com.explorenext.auth.repository;

import com.explorenext.auth.entity.EmailVerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, UUID> {

    Optional<EmailVerificationToken> findByTokenHashAndUsedFalseAndDeletedFalse(String tokenHash);

    Optional<EmailVerificationToken> findFirstByUserIdAndUsedFalseAndDeletedFalseOrderByCreatedAtDesc(UUID userId);

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE EmailVerificationToken t
            SET t.used = true, t.usedAt = :now
            WHERE t.user.id = :userId AND t.used = false AND t.deleted = false
            """)
    void invalidateActiveByUserId(@Param("userId") UUID userId, @Param("now") Instant now);
}
