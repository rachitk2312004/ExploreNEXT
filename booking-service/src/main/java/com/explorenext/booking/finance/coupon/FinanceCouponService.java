package com.explorenext.booking.finance.coupon;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.Coupon;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.request.CouponUpsertRequest;
import com.explorenext.booking.finance.dto.response.CouponResponse;
import com.explorenext.booking.finance.enums.CouponScope;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FinanceCouponService {
    private final CouponRepository couponRepository;

    @Transactional(readOnly = true)
    public CouponResponse validateCoupon(String code, BigDecimal subtotal, PlatformEntityType vertical, UUID partnerId) {
        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndActiveTrueAndDeletedFalse(code)
                .orElseThrow(() -> new BookingException("Coupon not found or inactive", HttpStatus.BAD_REQUEST));
        validateRules(coupon, subtotal, vertical, partnerId);
        return toResponse(coupon);
    }

    @Transactional
    public void redeemCoupon(String code) {
        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndActiveTrueAndDeletedFalse(code)
                .orElseThrow(() -> new BookingException("Coupon not found", HttpStatus.NOT_FOUND));
        coupon.setUsageCount(coupon.getUsageCount() + 1);
        couponRepository.save(coupon);
    }

    @Transactional
    public CouponResponse create(CouponUpsertRequest request) {
        Coupon coupon = apply(new Coupon(), request);
        return toResponse(couponRepository.save(coupon));
    }

    @Transactional
    public CouponResponse update(UUID id, CouponUpsertRequest request) {
        Coupon coupon = couponRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Coupon not found", HttpStatus.NOT_FOUND));
        return toResponse(couponRepository.save(apply(coupon, request)));
    }

    @Transactional(readOnly = true)
    public PageResponse<CouponResponse> list(int page, int size) {
        return PageResponse.from(couponRepository
                .findByDeletedFalseOrderByCreatedAtDesc(PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    @Transactional
    public CouponResponse deactivate(UUID id) {
        Coupon coupon = couponRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Coupon not found", HttpStatus.NOT_FOUND));
        coupon.setActive(false);
        return toResponse(couponRepository.save(coupon));
    }

    private void validateRules(Coupon coupon, BigDecimal subtotal, PlatformEntityType vertical, UUID partnerId) {
        LocalDate today = LocalDate.now();
        if (coupon.getValidFrom() != null && today.isBefore(coupon.getValidFrom())) {
            throw new BookingException("Coupon is not yet valid", HttpStatus.BAD_REQUEST);
        }
        if (coupon.getValidUntil() != null && today.isAfter(coupon.getValidUntil())) {
            throw new BookingException("Coupon has expired", HttpStatus.BAD_REQUEST);
        }
        if (coupon.getUsageLimit() != null && coupon.getUsageCount() >= coupon.getUsageLimit()) {
            throw new BookingException("Coupon usage limit reached", HttpStatus.BAD_REQUEST);
        }
        if (coupon.getMinSubtotal() != null && subtotal.compareTo(coupon.getMinSubtotal()) < 0) {
            throw new BookingException("Order subtotal below coupon minimum", HttpStatus.BAD_REQUEST);
        }
        if (coupon.getScope() == CouponScope.PARTNER && partnerId != null
                && coupon.getPartnerId() != null && !coupon.getPartnerId().equals(partnerId)) {
            throw new BookingException("Coupon not valid for this partner", HttpStatus.BAD_REQUEST);
        }
        if (coupon.getVertical() != null && !coupon.getVertical().isBlank() && vertical != null
                && !coupon.getVertical().equalsIgnoreCase(vertical.name())) {
            throw new BookingException("Coupon not valid for this vertical", HttpStatus.BAD_REQUEST);
        }
    }

    private boolean isApplicablePlatformCoupon(Coupon coupon, BigDecimal subtotal, LocalDate today) {
        if (coupon.getValidFrom() != null && today.isBefore(coupon.getValidFrom())) {
            return false;
        }
        if (coupon.getValidUntil() != null && today.isAfter(coupon.getValidUntil())) {
            return false;
        }
        if (coupon.getUsageLimit() != null && coupon.getUsageCount() >= coupon.getUsageLimit()) {
            return false;
        }
        if (coupon.getMinSubtotal() != null && subtotal.compareTo(coupon.getMinSubtotal()) < 0) {
            return false;
        }
        return true;
    }

    /**
     * Picks the platform coupon that yields the largest discount for the given subtotal,
     * ignoring vertical-specific coupons when no vertical is supplied.
     */
    @Transactional(readOnly = true)
    public Optional<CouponDiscount> suggestBestPlatformCoupon(BigDecimal subtotal) {
        if (subtotal == null || subtotal.signum() <= 0) {
            return Optional.empty();
        }
        LocalDate today = LocalDate.now();
        return couponRepository.findByActiveTrueAndDeletedFalseAndScope(CouponScope.PLATFORM).stream()
                .filter(c -> c.getVertical() == null || c.getVertical().isBlank())
                .filter(c -> isApplicablePlatformCoupon(c, subtotal, today))
                .map(c -> new CouponDiscount(c.getCode(), computeDiscount(c, subtotal)))
                .max(Comparator.comparing(CouponDiscount::discount));
    }

    public record CouponDiscount(String code, BigDecimal discount) {}

    public BigDecimal computeDiscount(Coupon coupon, BigDecimal subtotal) {
        BigDecimal discount;
        if (coupon.getPercentOff() != null) {
            discount = subtotal.multiply(coupon.getPercentOff())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscount() != null && discount.compareTo(coupon.getMaxDiscount()) > 0) {
                discount = coupon.getMaxDiscount();
            }
        } else if (coupon.getFlatOff() != null) {
            discount = coupon.getFlatOff();
        } else {
            discount = BigDecimal.ZERO;
        }
        return discount.min(subtotal);
    }

    private Coupon apply(Coupon coupon, CouponUpsertRequest r) {
        if (r.getCode() != null) coupon.setCode(r.getCode());
        coupon.setDescription(r.getDescription());
        coupon.setPercentOff(r.getPercentOff());
        coupon.setFlatOff(r.getFlatOff());
        coupon.setMaxDiscount(r.getMaxDiscount());
        coupon.setMinSubtotal(r.getMinSubtotal());
        coupon.setValidFrom(r.getValidFrom());
        coupon.setValidUntil(r.getValidUntil());
        coupon.setActive(r.isActive());
        coupon.setPartnerId(r.getPartnerId());
        if (r.getScope() != null) coupon.setScope(r.getScope());
        coupon.setUsageLimit(r.getUsageLimit());
        coupon.setVertical(r.getVertical());
        return coupon;
    }

    private CouponResponse toResponse(Coupon c) {
        return CouponResponse.builder()
                .id(c.getId())
                .code(c.getCode())
                .description(c.getDescription())
                .percentOff(c.getPercentOff())
                .flatOff(c.getFlatOff())
                .maxDiscount(c.getMaxDiscount())
                .minSubtotal(c.getMinSubtotal())
                .validFrom(c.getValidFrom())
                .validUntil(c.getValidUntil())
                .active(c.isActive())
                .partnerId(c.getPartnerId())
                .scope(c.getScope())
                .usageLimit(c.getUsageLimit())
                .usageCount(c.getUsageCount())
                .vertical(c.getVertical())
                .createdAt(c.getCreatedAt())
                .build();
    }
}
