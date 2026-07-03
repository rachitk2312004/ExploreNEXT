package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Amenity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AmenityRepository extends JpaRepository<Amenity, UUID> {
    List<Amenity> findByActiveTrueAndDeletedFalseOrderByCategoryAscLabelAsc();
    boolean existsByKeyAndDeletedFalse(String key);
}
