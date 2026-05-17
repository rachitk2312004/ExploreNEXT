package com.explorenext.booking.repository;

import com.explorenext.booking.entity.InventoryMedia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InventoryMediaRepository extends JpaRepository<InventoryMedia, UUID> {
    List<InventoryMedia> findByInventoryIdAndDeletedFalseOrderByDisplayOrderAsc(UUID inventoryId);
    long countByInventoryIdAndDeletedFalse(UUID inventoryId);
}
