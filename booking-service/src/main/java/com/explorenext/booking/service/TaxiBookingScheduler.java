package com.explorenext.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically auto-cancels stale REQUESTED rides that no operator accepted in time. */
@Component
@RequiredArgsConstructor
public class TaxiBookingScheduler {
    private final TaxiBookingService bookingService;

    @Scheduled(fixedDelay = 120_000L, initialDelay = 60_000L)
    public void expireStaleRequests() {
        bookingService.expireStaleRequests();
    }
}
