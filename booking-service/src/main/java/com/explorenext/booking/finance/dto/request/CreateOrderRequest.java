package com.explorenext.booking.finance.dto.request;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class CreateOrderRequest {
    @NotNull
    private PlatformEntityType entityType;

    @NotNull
    private UUID bookingId;
}
