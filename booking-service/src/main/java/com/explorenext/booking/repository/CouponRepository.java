package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Coupon;
import com.explorenext.booking.finance.enums.CouponScope;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CouponRepository extends JpaRepository<Coupon, UUID> {
    Optional<Coupon> findByCodeIgnoreCaseAndActiveTrueAndDeletedFalse(String code);

    Optional<Coupon> findByIdAndDeletedFalse(UUID id);

    Page<Coupon> findByDeletedFalseOrderByCreatedAtDesc(Pageable pageable);

    List<Coupon> findByActiveTrueAndDeletedFalseAndScope(CouponScope scope);
}
