package com.explorenext.booking.platform.policy;

import com.explorenext.booking.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MobilityRefundPolicyTest {

    @Test
    void bikeDefaults_matchPreviousHardcodedWindows() {
        AppProperties.MobilityWindowProperties bike = AppProperties.MobilityWindowProperties.hours(24, 6, "50");
        MobilityRefundPolicy policy = new MobilityRefundPolicy(bike);

        assertThat(policy.evaluate(24, new BigDecimal("100"), false).refundableAmount())
                .isEqualByComparingTo("100");
        assertThat(policy.evaluate(6, new BigDecimal("100"), false).refundableAmount())
                .isEqualByComparingTo("50.00");
        assertThat(policy.evaluate(5, new BigDecimal("100"), false).refundableAmount())
                .isEqualByComparingTo("0");
        assertThat(policy.evaluate(0, new BigDecimal("100"), true).refundableAmount())
                .isEqualByComparingTo("0");
    }

    @Test
    void configChange_doesNotRewriteHistoricalSnapshotStringSemantics() {
        AppProperties.MobilityWindowProperties original = AppProperties.MobilityWindowProperties.hours(24, 6, "50");
        String snap = new MobilityRefundPolicy(original)
                .evaluate(10, new BigDecimal("200"), false).configSnapshot();

        AppProperties.MobilityWindowProperties changed = AppProperties.MobilityWindowProperties.hours(48, 12, "25");
        // Historical snapshot remains the string captured at cancel time
        assertThat(snap).contains("fullBefore=24");
        assertThat(snap).contains("partialPercent=50");
        assertThat(new MobilityRefundPolicy(changed).evaluate(10, new BigDecimal("200"), false).configSnapshot())
                .contains("fullBefore=48");
    }

    @Test
    void validator_rejectsInvalidPercent() {
        AppProperties props = new AppProperties();
        props.getRefund().getBike().setPartialRefundPercent(new BigDecimal("150"));
        assertThatThrownBy(() -> new RefundPolicyValidator(props).validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("partial-refund-percent");
    }
}
