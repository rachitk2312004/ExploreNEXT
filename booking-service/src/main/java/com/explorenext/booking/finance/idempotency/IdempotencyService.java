package com.explorenext.booking.finance.idempotency;

import com.explorenext.booking.finance.entity.FinancePayment;
import com.explorenext.booking.finance.repository.FinancePaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Guards payment creation against duplicate client retries using the unique
 * {@code finance_payments.idempotency_key} column.
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {
    private final FinancePaymentRepository paymentRepository;

    /**
     * Returns the existing payment id when the key was already used; otherwise empty
     * so the caller can create a new payment row with that key.
     */
    @Transactional(readOnly = true)
    public Optional<UUID> checkAndStore(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        return paymentRepository.findByIdempotencyKeyAndDeletedFalse(key)
                .map(FinancePayment::getId);
    }
}
