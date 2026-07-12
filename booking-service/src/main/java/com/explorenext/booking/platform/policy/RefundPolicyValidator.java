package com.explorenext.booking.platform.policy;

import com.explorenext.booking.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Validates refund policy configuration at startup (including mobility windows).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefundPolicyValidator {

    private final AppProperties appProperties;

    @PostConstruct
    public void validate() {
        AppProperties.RefundProperties refund = appProperties.getRefund();
        validateStay(refund);
        validateMobility("taxi", refund.getTaxi());
        validateMobility("bus", refund.getBus());
        validateMobility("bike", refund.getBike());
        validateMobility("car", refund.getCar());
        log.info("Refund policies validated (partnerFullCompensation={})", refund.isPartnerFullCompensation());
    }

    private void validateStay(AppProperties.RefundProperties refund) {
        if (refund.getFullRefundDaysBefore() < refund.getPartialRefundDaysBefore()) {
            throw new IllegalStateException(
                    "app.refund.full-refund-days-before must be >= partial-refund-days-before");
        }
        validatePercent("app.refund.partial-refund-percent", refund.getPartialRefundPercent());
    }

    private void validateMobility(String name, AppProperties.MobilityWindowProperties window) {
        if (window == null) {
            throw new IllegalStateException("app.refund." + name + " is required");
        }
        if (window.getFullRefundBefore() < window.getPartialRefundBefore()) {
            throw new IllegalStateException(
                    "app.refund." + name + ".full-refund-before must be >= partial-refund-before");
        }
        validatePercent("app.refund." + name + ".partial-refund-percent", window.getPartialRefundPercent());
        String unit = window.getUnit() == null ? "" : window.getUnit().trim().toUpperCase();
        if (!"HOURS".equals(unit) && !"MINUTES".equals(unit)) {
            throw new IllegalStateException("app.refund." + name + ".unit must be HOURS or MINUTES");
        }
    }

    private static void validatePercent(String label, BigDecimal percent) {
        if (percent == null
                || percent.compareTo(BigDecimal.ZERO) < 0
                || percent.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalStateException(label + " must be between 0 and 100");
        }
    }
}
