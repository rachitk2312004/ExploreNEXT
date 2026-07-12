package com.explorenext.booking.dto.response;

import com.explorenext.booking.platform.dto.CancellationResult;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BusTripCancellationResponse {
    private BusTripResponse trip;
    private int bookingsFound;
    private int bookingsCancelled;
    private int alreadyCancelled;
    private int refundsInitiated;
    private int refundsConfirmed;
    private int refundsPending;
    private int refundsFailedOrReview;
    private int failures;
    @Builder.Default
    private List<CancellationResult> bookingResults = new ArrayList<>();
    private String message;
}
