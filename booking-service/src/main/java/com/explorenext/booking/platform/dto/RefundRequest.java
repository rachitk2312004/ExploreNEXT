package com.explorenext.booking.platform.dto;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefundRequest {
    @NotNull
    private PlatformEntityType entityType;
    @NotNull
    private UUID bookingId;
    @Size(max = 2000)
    private String reason;
}
