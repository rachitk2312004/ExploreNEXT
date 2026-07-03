package com.explorenext.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically expires stale PENDING hostel holds so their beds are released. */
@Component
@RequiredArgsConstructor
public class HostelBookingScheduler {
    private final HostelBookingService bookingService;

    @Scheduled(fixedDelay = 300_000L, initialDelay = 90_000L)
    public void expireHolds() {
        bookingService.expireStaleHolds();
    }
}
