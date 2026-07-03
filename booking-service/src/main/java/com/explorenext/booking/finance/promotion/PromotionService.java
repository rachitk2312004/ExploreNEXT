package com.explorenext.booking.finance.promotion;

import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.dto.request.PromotionUpsertRequest;
import com.explorenext.booking.finance.dto.response.PromotionResponse;
import com.explorenext.booking.finance.entity.FinancePromotion;
import com.explorenext.booking.finance.repository.FinancePromotionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PromotionService {
    private final FinancePromotionRepository promotionRepository;

    @Transactional(readOnly = true)
    public PromotionResponse validatePromo(String code, BigDecimal subtotal) {
        FinancePromotion promo = promotionRepository.findByCodeIgnoreCaseAndActiveTrueAndDeletedFalse(code)
                .orElseThrow(() -> new BookingException("Promotion not found or inactive", HttpStatus.BAD_REQUEST));
        validate(promo, subtotal);
        return toResponse(promo);
    }

    @Transactional(readOnly = true)
    public List<PromotionResponse> listActive() {
        return promotionRepository.findByActiveTrueAndDeletedFalseOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PromotionResponse create(PromotionUpsertRequest request) {
        FinancePromotion promo = apply(new FinancePromotion(), request);
        return toResponse(promotionRepository.save(promo));
    }

    @Transactional
    public PromotionResponse update(UUID id, PromotionUpsertRequest request) {
        FinancePromotion promo = promotionRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Promotion not found", HttpStatus.NOT_FOUND));
        return toResponse(promotionRepository.save(apply(promo, request)));
    }

    @Transactional(readOnly = true)
    public PageResponse<PromotionResponse> list(int page, int size) {
        return PageResponse.from(promotionRepository
                .findByDeletedFalseOrderByCreatedAtDesc(PageRequest.of(page, Math.min(size, 100)))
                .map(this::toResponse));
    }

    @Transactional
    public PromotionResponse deactivate(UUID id) {
        FinancePromotion promo = promotionRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Promotion not found", HttpStatus.NOT_FOUND));
        promo.setActive(false);
        return toResponse(promotionRepository.save(promo));
    }

    public BigDecimal computeDiscount(FinancePromotion promo, BigDecimal subtotal) {
        BigDecimal discount;
        if (promo.getPercentOff() != null) {
            discount = subtotal.multiply(promo.getPercentOff())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (promo.getMaxDiscount() != null && discount.compareTo(promo.getMaxDiscount()) > 0) {
                discount = promo.getMaxDiscount();
            }
        } else if (promo.getFlatOff() != null) {
            discount = promo.getFlatOff();
        } else {
            discount = BigDecimal.ZERO;
        }
        return discount.min(subtotal);
    }

    private void validate(FinancePromotion promo, BigDecimal subtotal) {
        LocalDate today = LocalDate.now();
        if (promo.getValidFrom() != null && today.isBefore(promo.getValidFrom())) {
            throw new BookingException("Promotion is not yet valid", HttpStatus.BAD_REQUEST);
        }
        if (promo.getValidUntil() != null && today.isAfter(promo.getValidUntil())) {
            throw new BookingException("Promotion has expired", HttpStatus.BAD_REQUEST);
        }
        if (promo.getUsageLimit() != null && promo.getUsageCount() >= promo.getUsageLimit()) {
            throw new BookingException("Promotion usage limit reached", HttpStatus.BAD_REQUEST);
        }
        if (promo.getMinSubtotal() != null && subtotal.compareTo(promo.getMinSubtotal()) < 0) {
            throw new BookingException("Order subtotal below promotion minimum", HttpStatus.BAD_REQUEST);
        }
    }

    private FinancePromotion apply(FinancePromotion promo, PromotionUpsertRequest r) {
        if (r.getCode() != null) promo.setCode(r.getCode());
        if (r.getName() != null) promo.setName(r.getName());
        promo.setDescription(r.getDescription());
        if (r.getPromotionType() != null) promo.setPromotionType(r.getPromotionType());
        promo.setPercentOff(r.getPercentOff());
        promo.setFlatOff(r.getFlatOff());
        promo.setMaxDiscount(r.getMaxDiscount());
        promo.setMinSubtotal(r.getMinSubtotal());
        promo.setValidFrom(r.getValidFrom());
        promo.setValidUntil(r.getValidUntil());
        promo.setFeatured(r.isFeatured());
        promo.setSeasonal(r.isSeasonal());
        promo.setVertical(r.getVertical());
        promo.setUsageLimit(r.getUsageLimit());
        promo.setActive(r.isActive());
        return promo;
    }

    private PromotionResponse toResponse(FinancePromotion p) {
        return PromotionResponse.builder()
                .id(p.getId())
                .code(p.getCode())
                .name(p.getName())
                .description(p.getDescription())
                .promotionType(p.getPromotionType())
                .percentOff(p.getPercentOff())
                .flatOff(p.getFlatOff())
                .maxDiscount(p.getMaxDiscount())
                .minSubtotal(p.getMinSubtotal())
                .validFrom(p.getValidFrom())
                .validUntil(p.getValidUntil())
                .featured(p.isFeatured())
                .seasonal(p.isSeasonal())
                .vertical(p.getVertical())
                .usageLimit(p.getUsageLimit())
                .usageCount(p.getUsageCount())
                .active(p.isActive())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
