package com.explorenext.booking.platform.repository;

import com.explorenext.booking.platform.entity.FeaturedListing;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeaturedListingRepository extends JpaRepository<FeaturedListing, UUID> {
    Optional<FeaturedListing> findByEntityTypeAndEntityIdAndDeletedFalse(PlatformEntityType entityType, UUID entityId);

    List<FeaturedListing> findByEntityTypeAndFeaturedTrueAndDeletedFalse(PlatformEntityType entityType);
}
