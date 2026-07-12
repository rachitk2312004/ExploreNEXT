package com.explorenext.auth.repository;

import com.explorenext.auth.entity.Subscription;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    Optional<Subscription> findByUserAndDeletedFalse(User user);

    Optional<Subscription> findByExternalSubscriptionIdAndDeletedFalse(String externalSubscriptionId);

    Optional<Subscription> findByPendingCheckoutSubscriptionIdAndDeletedFalse(String pendingCheckoutSubscriptionId);

    @Query("""
            SELECT s FROM Subscription s
            WHERE s.deleted = false
              AND s.paymentProvider = 'RAZORPAY'
              AND s.externalSubscriptionId IS NOT NULL
              AND s.status IN :statuses
            """)
    List<Subscription> findReconciliationCandidates(@Param("statuses") Collection<SubscriptionStatus> statuses);

    @Query("""
            SELECT s FROM Subscription s
            WHERE s.deleted = false
              AND s.type = com.explorenext.auth.enums.SubscriptionType.PREMIUM
              AND s.currentPeriodEnd IS NOT NULL
              AND s.currentPeriodEnd < :now
              AND s.status IN (
                  com.explorenext.auth.enums.SubscriptionStatus.ACTIVE,
                  com.explorenext.auth.enums.SubscriptionStatus.CANCEL_AT_PERIOD_END)
            """)
    List<Subscription> findExpiredEntitlements(@Param("now") Instant now);
}
