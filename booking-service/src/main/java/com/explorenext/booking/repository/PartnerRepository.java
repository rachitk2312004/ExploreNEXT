package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.PartnerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PartnerRepository extends JpaRepository<Partner, UUID> {
    Optional<Partner> findByUserIdAndDeletedFalse(UUID userId);
    Page<Partner> findByStatusAndDeletedFalse(PartnerStatus status, Pageable pageable);
    boolean existsByUserIdAndDeletedFalse(UUID userId);
}
