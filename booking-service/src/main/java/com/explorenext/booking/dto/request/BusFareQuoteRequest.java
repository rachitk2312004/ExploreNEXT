package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusFareQuoteRequest {
    @NotNull
    private UUID tripId;
    @NotEmpty
    private List<SeatSelectionRequest> seats;
    @Size(max = 64)
    private String couponCode;
}
