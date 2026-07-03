package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.HouseCalendarResponse;
import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.entity.House;
import com.explorenext.booking.entity.HouseCalendarDay;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.HouseCalendarDayRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Whole-house availability + inventory engine. A {@code house_calendar} row marks
 * a date booked (guest hold) or blocked (owner block / cleaning / maintenance);
 * absence of a row means the date is open. The unique (house_id, date) constraint
 * makes double-booking impossible. Booking holds are released on
 * cancellation/expiry/checkout, restoring availability automatically.
 */
@Service
@RequiredArgsConstructor
public class HouseAvailabilityService {
    private final HouseCalendarDayRepository calendarRepository;
    private final HousePricingService pricingService;

    // ── Calendar ────────────────────────────────────────────────────────────

    public HouseCalendarResponse buildCalendar(House house, LocalDate from, LocalDate to) {
        if (from == null) {
            from = LocalDate.now();
        }
        if (to == null) {
            to = from.plusDays(60);
        }
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        Map<LocalDate, HouseCalendarDay> byDate = calendarRepository
                .findByHouseIdAndDateBetweenAndDeletedFalse(house.getId(), from, to).stream()
                .collect(Collectors.toMap(HouseCalendarDay::getDate, r -> r, (a, b) -> a));

        LocalDate today = LocalDate.now();
        List<HouseCalendarResponse.Day> days = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            HouseCalendarDay row = byDate.get(d);
            boolean booked = row != null && row.isBooked();
            boolean blocked = row != null && row.isBlocked();
            boolean cleaning = row != null && row.isCleaningDay();
            boolean maintenance = row != null && row.isMaintenance();
            boolean available = row == null || (!booked && !blocked && !cleaning && !maintenance);
            PriceBreakdownResponse.NightlyRate rate = pricingService.nightlyRateFor(house, d);
            days.add(HouseCalendarResponse.Day.builder()
                    .date(d)
                    .available(available && !d.isBefore(today))
                    .booked(booked)
                    .blocked(blocked)
                    .cleaningDay(cleaning)
                    .maintenance(maintenance)
                    .past(d.isBefore(today))
                    .price(row != null && row.getPriceOverride() != null ? row.getPriceOverride() : rate.getRate())
                    .rateType(rate.getRateType())
                    .build());
        }
        return HouseCalendarResponse.builder()
                .houseId(house.getId())
                .houseName(house.getName())
                .from(from)
                .to(to)
                .days(days)
                .build();
    }

    // ── Booking inventory ─────────────────────────────────────────────────────

    /** Throws if any night in [checkIn, checkOut) is booked, blocked, cleaning, or under maintenance. */
    public void ensureAvailable(House house, LocalDate checkIn, LocalDate checkOut) {
        Map<LocalDate, HouseCalendarDay> byDate = calendarRepository
                .findByHouseIdAndDateBetweenAndDeletedFalse(house.getId(), checkIn, checkOut.minusDays(1)).stream()
                .collect(Collectors.toMap(HouseCalendarDay::getDate, r -> r, (a, b) -> a));
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
            HouseCalendarDay row = byDate.get(d);
            if (row != null && (row.isBooked() || row.isBlocked() || row.isCleaningDay() || row.isMaintenance())) {
                throw new BookingException("The property is not available on " + d, HttpStatus.CONFLICT);
            }
        }
    }

    @Transactional
    public void holdDates(UUID bookingId, UUID houseId, LocalDate checkIn, LocalDate checkOut) {
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
            HouseCalendarDay existing = calendarRepository.findByHouseIdAndDateAndDeletedFalse(houseId, d).orElse(null);
            if (existing != null) {
                if (existing.isBooked() || existing.isBlocked() || existing.isCleaningDay() || existing.isMaintenance()) {
                    throw new BookingException("The property is not available on " + d, HttpStatus.CONFLICT);
                }
                existing.setBooked(true);
                existing.setBookingId(bookingId);
                calendarRepository.save(existing);
            } else {
                calendarRepository.save(HouseCalendarDay.builder()
                        .houseId(houseId)
                        .date(d)
                        .booked(true)
                        .bookingId(bookingId)
                        .build());
            }
        }
    }

    @Transactional
    public void releaseDates(UUID bookingId) {
        List<HouseCalendarDay> rows = calendarRepository.findByBookingIdAndDeletedFalse(bookingId);
        calendarRepository.deleteAll(rows);
    }

    // ── Owner blocks ──────────────────────────────────────────────────────────

    @Transactional
    public void block(House house, LocalDate from, LocalDate to, String reason, boolean maintenance, boolean cleaning) {
        validateNotPast(from);
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        Map<LocalDate, HouseCalendarDay> byDate = calendarRepository
                .findByHouseIdAndDateBetweenAndDeletedFalse(house.getId(), from, to).stream()
                .collect(Collectors.toMap(HouseCalendarDay::getDate, r -> r, (a, b) -> a));
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            HouseCalendarDay row = byDate.get(d);
            if (row != null && row.isBooked()) {
                throw new BookingException("Cannot block " + d + ": the property is booked", HttpStatus.CONFLICT);
            }
            if (row == null) {
                row = HouseCalendarDay.builder().houseId(house.getId()).date(d).build();
            }
            row.setBlocked(!cleaning && !maintenance);
            row.setCleaningDay(cleaning);
            row.setMaintenance(maintenance);
            row.setBlockReason(reason);
            calendarRepository.save(row);
        }
    }

    @Transactional
    public void reopen(House house, LocalDate from, LocalDate to) {
        validateNotPast(from);
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        List<HouseCalendarDay> rows = calendarRepository
                .findByHouseIdAndDateBetweenAndDeletedFalse(house.getId(), from, to).stream()
                .filter(r -> r.getBookingId() == null && !r.isBooked()) // never remove active booking holds
                .collect(Collectors.toList());
        calendarRepository.deleteAll(rows);
    }

    /** Number of open (bookable) nights within a window, used for occupancy stats. */
    public long bookedNights(House house, LocalDate from, LocalDate to) {
        return calendarRepository.findByHouseIdAndDateBetweenAndDeletedFalse(house.getId(), from, to).stream()
                .filter(HouseCalendarDay::isBooked)
                .count();
    }

    private void validateNotPast(LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new BookingException("Cannot edit availability for past dates", HttpStatus.BAD_REQUEST);
        }
    }
}
