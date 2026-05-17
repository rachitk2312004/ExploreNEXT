package com.explorenext.auth.repository;

import com.explorenext.auth.entity.PartnerProfile;
import com.explorenext.auth.enums.PartnerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PartnerProfileRepository extends JpaRepository<PartnerProfile, UUID> {

    Page<PartnerProfile> findByStatusAndDeletedFalse(PartnerStatus status, Pageable pageable);

    Optional<PartnerProfile> findByIdAndDeletedFalse(UUID id);
}
