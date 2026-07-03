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
import java.util.List;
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

    @Query("SELECT COUNT(i) FROM Inventory i WHERE i.deleted = false AND i.partner.id = :partnerId")
    long countByPartner(@Param("partnerId") UUID partnerId);

    @Query("SELECT COUNT(i) FROM Inventory i WHERE i.deleted = false AND i.partner.id = :partnerId AND i.status = :status")
    long countByPartnerAndStatus(@Param("partnerId") UUID partnerId, @Param("status") InventoryStatus status);

    @Query("""
            SELECT i FROM Inventory i
            WHERE i.deleted = false AND i.partner.id = :partnerId
            AND (:status IS NULL OR i.status = :status)
            AND (:search IS NULL OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(i.city) LIKE LOWER(CONCAT('%', :search, '%')))
            AND (:city IS NULL OR LOWER(i.city) = LOWER(:city))
            AND (:type IS NULL OR i.inventoryType = :type)
            """)
    Page<Inventory> findByPartnerFiltered(@Param("partnerId") UUID partnerId,
                                          @Param("status") InventoryStatus status,
                                          @Param("search") String search,
                                          @Param("city") String city,
                                          @Param("type") InventoryType type,
                                          Pageable pageable);

    @Query("""
            SELECT i.inventoryType, COUNT(i) FROM Inventory i
            WHERE i.deleted = false AND i.partner.id = :partnerId
            GROUP BY i.inventoryType
            """)
    List<Object[]> countByTypeForPartner(@Param("partnerId") UUID partnerId);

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
