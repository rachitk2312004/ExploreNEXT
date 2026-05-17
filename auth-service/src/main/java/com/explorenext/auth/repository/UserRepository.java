package com.explorenext.auth.repository;

import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.AuthProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.userRoles ur LEFT JOIN FETCH ur.role WHERE u.email = :email AND u.deleted = false")
    Optional<User> findByEmailWithRoles(String email);

    Optional<User> findByEmailAndDeletedFalse(String email);

    boolean existsByEmailAndDeletedFalse(String email);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM User u WHERE u.phoneNumber = :phoneNumber AND u.deleted = false")
    boolean existsByPhoneNumberAndDeletedFalse(String phoneNumber);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.userRoles ur LEFT JOIN FETCH ur.role WHERE u.id = :id AND u.deleted = false")
    Optional<User> findByIdWithRoles(UUID id);

    @Query("""
            SELECT u FROM User u
            LEFT JOIN FETCH u.userRoles ur
            LEFT JOIN FETCH ur.role
            WHERE u.providerId = :providerId AND u.deleted = false
            """)
    Optional<User> findByProviderIdWithRoles(String providerId);

    @Query("""
            SELECT u FROM User u
            LEFT JOIN FETCH u.userRoles ur
            LEFT JOIN FETCH ur.role
            WHERE u.authProvider = :authProvider AND u.providerId = :providerId AND u.deleted = false
            """)
    Optional<User> findByAuthProviderAndProviderIdWithRoles(AuthProvider authProvider, String providerId);
}
