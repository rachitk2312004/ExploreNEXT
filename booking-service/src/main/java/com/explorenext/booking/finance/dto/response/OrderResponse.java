package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.FinanceOrderStatus;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class OrderResponse {
    private UUID id;
    private String orderNumber;
    private PlatformEntityType entityType;
    private UUID bookingId;
    private UUID userId;
    private UUID partnerId;
    private String currency;
    private BigDecimal subtotal;
    private String couponCode;
    private BigDecimal couponAmount;
    private BigDecimal platformFee;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private BigDecimal gstPercent;
    private FinanceOrderStatus status;
    private String description;
    private List<OrderItemResponse> items;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    public static class OrderItemResponse {
        private UUID id;
        private String label;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal amount;
        private String itemType;
    }
}
