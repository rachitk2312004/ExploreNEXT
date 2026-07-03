package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.InventoryStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateListingStatusRequest {
    @NotNull
    private InventoryStatus status;
}
