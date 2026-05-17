package com.explorenext.place.repository;

import com.explorenext.place.entity.PlaceMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface PlaceMediaRepository extends JpaRepository<PlaceMedia, UUID> {
    long countByPlaceIdAndDeletedFalse(UUID placeId);
}
