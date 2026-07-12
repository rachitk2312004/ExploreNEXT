package com.explorenext.booking.finance.payment;

import com.explorenext.booking.finance.spi.RefundResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class MockPaymentProviderRefundIdempotencyTest {

    @Test
    void sameIdempotencyKey_returnsSameProviderRefundId() {
        MockPaymentProvider mock = new MockPaymentProvider(new ObjectMapper());
        String key = "cancel-refund-hotel-" + UUID.randomUUID();
        RefundResult first = mock.refundPayment("pay_1", new BigDecimal("100"), "r", key);
        RefundResult second = mock.refundPayment("pay_1", new BigDecimal("100"), "r", key);
        assertThat(second.providerRefundId()).isEqualTo(first.providerRefundId());
        Optional<RefundResult> found = mock.findRefundByIdempotencyKey("pay_1", key);
        assertThat(found).isPresent();
        assertThat(found.get().providerRefundId()).isEqualTo(first.providerRefundId());
    }

    @Test
    void concurrentRefunds_withSameKey_areExactlyOnce() throws Exception {
        MockPaymentProvider mock = new MockPaymentProvider(new ObjectMapper());
        String key = "cancel-refund-bus-" + UUID.randomUUID();
        var pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        Future<?>[] futures = new Future<?>[8];
        for (int i = 0; i < 8; i++) {
            futures[i] = pool.submit(() -> {
                start.await();
                return mock.refundPayment("pay_x", new BigDecimal("50"), "r", key);
            });
        }
        start.countDown();
        String firstId = null;
        for (Future<?> f : futures) {
            RefundResult result = (RefundResult) f.get(5, TimeUnit.SECONDS);
            if (firstId == null) {
                firstId = result.providerRefundId();
            } else {
                assertThat(result.providerRefundId()).isEqualTo(firstId);
            }
        }
        pool.shutdownNow();
    }
}
