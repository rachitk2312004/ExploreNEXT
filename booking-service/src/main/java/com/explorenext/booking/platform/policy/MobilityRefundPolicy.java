package com.explorenext.booking.platform.policy;

import com.explorenext.booking.config.AppProperties;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Shared mobility window math used by taxi/bus/bike/car refund sources.
 */
@RequiredArgsConstructor
public final class MobilityRefundPolicy {
    private final AppProperties.MobilityWindowProperties window;

    public PolicyResult evaluate(long unitsUntilStart, BigDecimal paid, boolean alreadyStarted) {
        if (alreadyStarted) {
            return new PolicyResult(BigDecimal.ZERO,
                    "No refund: service has already started or completed.",
                    snapshot(unitsUntilStart, BigDecimal.ZERO, paid, true));
        }
        BigDecimal refundable;
        String note;
        String unitLabel = "MINUTES".equalsIgnoreCase(window.getUnit()) ? "minute(s)" : "hour(s)";
        if (unitsUntilStart >= window.getFullRefundBefore()) {
            refundable = paid;
            note = "Full refund: cancelled " + unitsUntilStart + " " + unitLabel + " before start.";
        } else if (unitsUntilStart >= window.getPartialRefundBefore()) {
            refundable = paid.multiply(window.getPartialRefundPercent())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            note = window.getPartialRefundPercent() + "% partial refund: cancelled close to start.";
        } else {
            refundable = BigDecimal.ZERO;
            note = "No refund: cancelled within " + window.getPartialRefundBefore() + " " + unitLabel + " of start.";
        }
        return new PolicyResult(refundable, note, snapshot(unitsUntilStart, refundable, paid, false));
    }

    private String snapshot(long unitsUntilStart, BigDecimal refundable, BigDecimal paid, boolean started) {
        return "unit=" + window.getUnit()
                + ";fullBefore=" + window.getFullRefundBefore()
                + ";partialBefore=" + window.getPartialRefundBefore()
                + ";partialPercent=" + window.getPartialRefundPercent()
                + ";unitsUntilStart=" + unitsUntilStart
                + ";started=" + started
                + ";paid=" + paid
                + ";refundable=" + refundable;
    }

    public record PolicyResult(BigDecimal refundableAmount, String policyNote, String configSnapshot) {}
}
