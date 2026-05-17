package com.explorenext.trip.repository;

import com.explorenext.trip.entity.SavedTripMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SavedTripMemberRepository extends JpaRepository<SavedTripMember, UUID> {
    List<SavedTripMember> findByOwnerUserIdAndDeletedFalseOrderByFullNameAsc(UUID ownerUserId);

    Optional<SavedTripMember> findByIdAndOwnerUserIdAndDeletedFalse(UUID id, UUID ownerUserId);
}
