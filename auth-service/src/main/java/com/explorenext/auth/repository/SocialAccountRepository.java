package com.explorenext.auth.repository;

import com.explorenext.auth.entity.SocialAccount;
import com.explorenext.auth.enums.SocialProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SocialAccountRepository extends JpaRepository<SocialAccount, UUID> {

    @Query("""
            SELECT sa FROM SocialAccount sa
            JOIN FETCH sa.user u
            LEFT JOIN FETCH u.userRoles ur
            LEFT JOIN FETCH ur.role
            WHERE sa.provider = :provider AND sa.providerUserId = :providerUserId AND sa.deleted = false
            """)
    Optional<SocialAccount> findByProviderAndProviderUserIdWithUser(SocialProvider provider, String providerUserId);
}
