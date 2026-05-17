package com.explorenext.booking.repository;

import com.explorenext.booking.entity.InventoryAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface InventoryAvailabilityRepository extends JpaRepository<InventoryAvailability, UUID> {
    List<InventoryAvailability> findByInventoryIdAndDeletedFalseOrderBySlotStartAsc(UUID inventoryId);

    @Query("""
            SELECT a FROM InventoryAvailability a
            WHERE a.inventory.id = :inventoryId AND a.deleted = false AND a.blocked = false
            AND a.slotStart < :checkOut AND a.slotEnd > :checkIn
            AND (a.totalUnits - a.bookedUnits) >= :units
            """)
    List<InventoryAvailability> findAvailableSlots(@Param("inventoryId") UUID inventoryId,
                                                   @Param("checkIn") Instant checkIn,
                                                   @Param("checkOut") Instant checkOut,
                                                   @Param("units") int units);
}
