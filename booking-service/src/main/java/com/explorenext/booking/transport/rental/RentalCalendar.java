package com.explorenext.booking.transport.rental;

import org.springframework.stereotype.Component;

import java.time.*;
import java.util.List;

/**
 * Calendar helpers for rental period classification (weekend, billing units).
 * Shared by bike and car rental.
 */
@Component
public class RentalCalendar {

    public boolean isWeekend(Instant instant, ZoneId zone) {
        DayOfWeek dow = instant.atZone(zone).getDayOfWeek();
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
    }

    public boolean periodTouchesWeekend(RentalPeriod period, ZoneId zone) {
        LocalDate start = period.pickupAt().atZone(zone).toLocalDate();
        LocalDate end = period.returnAt().atZone(zone).toLocalDate();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            DayOfWeek dow = d.getDayOfWeek();
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) return true;
        }
        return false;
    }

    public RentalType inferBestType(RentalPeriod period) {
        long hours = period.hours();
        if (hours <= 4) return RentalType.HOURLY;
        if (hours <= 12) return RentalType.HALF_DAY;
        if (hours <= 24) return RentalType.FULL_DAY;
        if (hours <= 24 * 7) return RentalType.WEEKLY;
        return RentalType.MONTHLY;
    }
}
