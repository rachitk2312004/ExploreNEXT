package com.explorenext.place.repository;

import com.explorenext.place.entity.Place;
import com.explorenext.place.enums.PlaceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlaceRepository extends JpaRepository<Place, UUID> {

    Optional<Place> findBySlugAndDeletedFalse(String slug);

    @Query("""
            SELECT DISTINCT p FROM Place p
            LEFT JOIN FETCH p.categories
            LEFT JOIN FETCH p.media
            LEFT JOIN FETCH p.ticket
            WHERE p.id IN :ids AND p.deleted = false AND p.status = 'APPROVED'
            """)
    List<Place> findApprovedByIdInWithDetails(@Param("ids") List<UUID> ids);

    @Query("""
            SELECT DISTINCT p FROM Place p
            LEFT JOIN FETCH p.categories
            LEFT JOIN FETCH p.media
            WHERE p.slug = :slug AND p.deleted = false AND p.status = 'APPROVED'
            """)
    Optional<Place> findApprovedBySlugWithDetails(@Param("slug") String slug);

    @Query(value = """
            SELECT p.* FROM places p
            WHERE p.deleted = false AND p.status = 'APPROVED'
            AND (:city IS NULL OR LOWER(p.city) LIKE LOWER(CONCAT('%', :city, '%'))
                 OR LOWER(p.district) LIKE LOWER(CONCAT('%', :city, '%'))
                 OR LOWER(p.state) LIKE LOWER(CONCAT('%', :city, '%')))
            AND (:q IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
                 OR LOWER(p.city) LIKE LOWER(CONCAT('%', :q, '%')))
            AND (:minRating IS NULL OR p.average_rating >= :minRating)
            AND (:freeOnly IS NULL OR :freeOnly = false OR EXISTS (
                SELECT 1 FROM place_tickets t WHERE t.place_id = p.id AND t.free_entry = true))
            AND (:familyFriendly IS NULL OR p.family_friendly = :familyFriendly)
            AND (:categoryCount = 0 OR (
                SELECT COUNT(DISTINCT pc.category_id) FROM place_categories pc
                JOIN categories c ON c.id = pc.category_id
                WHERE pc.place_id = p.id AND c.slug IN (:categorySlugs)
            ) = :categoryCount)
            AND (:lat IS NULL OR :lng IS NULL OR :radiusKm IS NULL OR (
                6371 * acos(cos(radians(:lat)) * cos(radians(p.latitude))
                * cos(radians(p.longitude) - radians(:lng))
                + sin(radians(:lat)) * sin(radians(p.latitude)))
            ) <= :radiusKm)
            ORDER BY p.average_rating DESC, p.name ASC
            """,
            countQuery = """
            SELECT COUNT(*) FROM places p
            WHERE p.deleted = false AND p.status = 'APPROVED'
            AND (:city IS NULL OR LOWER(p.city) LIKE LOWER(CONCAT('%', :city, '%'))
                 OR LOWER(p.district) LIKE LOWER(CONCAT('%', :city, '%'))
                 OR LOWER(p.state) LIKE LOWER(CONCAT('%', :city, '%')))
            AND (:q IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
                 OR LOWER(p.city) LIKE LOWER(CONCAT('%', :q, '%')))
            AND (:minRating IS NULL OR p.average_rating >= :minRating)
            AND (:freeOnly IS NULL OR :freeOnly = false OR EXISTS (
                SELECT 1 FROM place_tickets t WHERE t.place_id = p.id AND t.free_entry = true))
            AND (:familyFriendly IS NULL OR p.family_friendly = :familyFriendly)
            AND (:categoryCount = 0 OR (
                SELECT COUNT(DISTINCT pc.category_id) FROM place_categories pc
                JOIN categories c ON c.id = pc.category_id
                WHERE pc.place_id = p.id AND c.slug IN (:categorySlugs)
            ) = :categoryCount)
            AND (:lat IS NULL OR :lng IS NULL OR :radiusKm IS NULL OR (
                6371 * acos(cos(radians(:lat)) * cos(radians(p.latitude))
                * cos(radians(p.longitude) - radians(:lng))
                + sin(radians(:lat)) * sin(radians(p.latitude)))
            ) <= :radiusKm)
            """,
            nativeQuery = true)
    Page<Place> searchPlaces(
            @Param("city") String city,
            @Param("q") String query,
            @Param("categorySlugs") List<String> categorySlugs,
            @Param("categoryCount") int categoryCount,
            @Param("lat") Double lat,
            @Param("lng") Double lng,
            @Param("radiusKm") Double radiusKm,
            @Param("minRating") Double minRating,
            @Param("freeOnly") Boolean freeOnly,
            @Param("familyFriendly") Boolean familyFriendly,
            Pageable pageable);

    Page<Place> findByStatusAndDeletedFalse(PlaceStatus status, Pageable pageable);

    Page<Place> findByDeletedFalse(Pageable pageable);
}
