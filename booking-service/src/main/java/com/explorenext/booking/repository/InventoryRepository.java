package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Inventory;
import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.enums.InventoryType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface InventoryRepository extends JpaRepository<Inventory, UUID> {
    Optional<Inventory> findByIdAndDeletedFalse(UUID id);
    Optional<Inventory> findBySlugAndDeletedFalse(String slug);
    Page<Inventory> findByPartnerIdAndDeletedFalse(UUID partnerId, Pageable pageable);

    @Query("""
            SELECT i FROM Inventory i
            WHERE i.deleted = false AND i.partner.userId = :userId
            """)
    Page<Inventory> findByPartnerUserIdAndDeletedFalse(@Param("userId") UUID userId, Pageable pageable);
    boolean existsBySlugAndDeletedFalse(String slug);

    @Query("""
            SELECT i FROM Inventory i WHERE i.deleted = false AND i.status = :status
            AND (:city IS NULL OR LOWER(i.city) = LOWER(:city))
            AND (:type IS NULL OR i.inventoryType = :type)
            AND (:minPrice IS NULL OR i.basePrice >= :minPrice)
            AND (:maxPrice IS NULL OR i.basePrice <= :maxPrice)
            """)
    Page<Inventory> search(@Param("city") String city,
                           @Param("type") InventoryType type,
                           @Param("minPrice") BigDecimal minPrice,
                           @Param("maxPrice") BigDecimal maxPrice,
                           @Param("status") InventoryStatus status,
                           Pageable pageable);
}
