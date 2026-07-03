package com.explorenext.booking.finance.repository;

import com.explorenext.booking.finance.entity.FinanceOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FinanceOrderItemRepository extends JpaRepository<FinanceOrderItem, UUID> {
    List<FinanceOrderItem> findByOrderIdAndDeletedFalse(UUID orderId);
}
