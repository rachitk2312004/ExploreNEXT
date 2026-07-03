package com.explorenext.booking.repository;

import com.explorenext.booking.entity.PropertyImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyImageRepository extends JpaRepository<PropertyImage, UUID> {
    List<PropertyImage> findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(String ownerType, UUID ownerId);
    Optional<PropertyImage> findByIdAndDeletedFalse(UUID id);
    long countByOwnerTypeAndOwnerIdAndDeletedFalse(String ownerType, UUID ownerId);
}
