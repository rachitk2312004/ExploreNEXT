package com.explorenext.booking.repository;

import com.explorenext.booking.entity.PlaceSuggestion;
import com.explorenext.booking.enums.PlaceSuggestionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlaceSuggestionRepository extends JpaRepository<PlaceSuggestion, UUID> {
    Page<PlaceSuggestion> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId, Pageable pageable);

    boolean existsByPartnerIdAndNameIgnoreCaseAndCityIgnoreCaseAndDeletedFalseAndStatus(
            UUID partnerId, String name, String city, PlaceSuggestionStatus status);

    Optional<PlaceSuggestion> findByIdAndPartnerIdAndDeletedFalse(UUID id, UUID partnerId);
}
