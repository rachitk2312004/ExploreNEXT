package com.explorenext.place.repository;

import com.explorenext.place.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {
    Optional<Category> findBySlugAndDeletedFalse(String slug);
    List<Category> findByActiveTrueAndDeletedFalseOrderByNameAsc();

    List<Category> findByDeletedFalseOrderByNameAsc();

    @Query("""
            SELECT DISTINCT c FROM Category c
            JOIN Place p JOIN p.categories pc ON pc = c
            WHERE p.deleted = false AND p.status = 'APPROVED'
            AND (:city IS NULL OR LOWER(p.city) LIKE LOWER(CONCAT('%', :city, '%'))
                 OR LOWER(p.district) LIKE LOWER(CONCAT('%', :city, '%'))
                 OR LOWER(p.state) LIKE LOWER(CONCAT('%', :city, '%')))
            AND c.active = true AND c.deleted = false
            ORDER BY c.name
            """)
    List<Category> findAvailableForLocation(@Param("city") String city);
}
