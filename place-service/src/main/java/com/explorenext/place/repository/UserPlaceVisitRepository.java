package com.explorenext.place.repository;

import com.explorenext.place.entity.UserPlaceVisit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserPlaceVisitRepository extends JpaRepository<UserPlaceVisit, UUID> {
    boolean existsByUserIdAndPlaceIdAndDeletedFalse(UUID userId, UUID placeId);
}
