package com.explorenext.trip.repository;

import com.explorenext.trip.entity.TripMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TripMemberRepository extends JpaRepository<TripMember, UUID> {
    List<TripMember> findByTripIdAndDeletedFalseOrderByCreatedAtAsc(UUID tripId);

    Optional<TripMember> findByIdAndTripIdAndDeletedFalse(UUID id, UUID tripId);
}
