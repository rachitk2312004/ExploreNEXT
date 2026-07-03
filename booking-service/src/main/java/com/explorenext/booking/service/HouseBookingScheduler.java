package com.explorenext.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically expires stale PENDING house holds so their dates are released. */
@Component
@RequiredArgsConstructor
public class HouseBookingScheduler {
    private final HouseBookingService bookingService;

    @Scheduled(fixedDelay = 300_000L, initialDelay = 120_000L)
    public void expireHolds() {
        bookingService.expireStaleHolds();
    }
}
