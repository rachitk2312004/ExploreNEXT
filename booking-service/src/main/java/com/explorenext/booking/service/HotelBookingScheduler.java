package com.explorenext.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically expires stale PENDING holds so their inventory is released. */
@Component
@RequiredArgsConstructor
public class HotelBookingScheduler {
    private final HotelBookingService bookingService;

    @Scheduled(fixedDelay = 300_000L, initialDelay = 60_000L)
    public void expireHolds() {
        bookingService.expireStaleHolds();
    }
}
