package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinancePromotion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FinancePromotionRepository extends JpaRepository<FinancePromotion, UUID> {
    Optional<FinancePromotion> findByCodeIgnoreCaseAndActiveTrueAndDeletedFalse(String code);

    Optional<FinancePromotion> findByIdAndDeletedFalse(UUID id);

    List<FinancePromotion> findByActiveTrueAndDeletedFalseOrderByCreatedAtDesc();

    Page<FinancePromotion> findByDeletedFalseOrderByCreatedAtDesc(Pageable pageable);
}
