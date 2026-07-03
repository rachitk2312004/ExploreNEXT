package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.dto.response.RoomAvailabilityResponse;
import com.explorenext.booking.entity.HotelBooking;
import com.explorenext.booking.entity.HotelRoom;
import com.explorenext.booking.entity.HotelRoomAvailability;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.HotelRoomAvailabilityRepository;
import com.explorenext.booking.repository.HotelBookingRepository;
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

/**
 * Availability + inventory engine for hotel rooms. Open inventory per date is
 * derived as {@code openUnits(date) - bookedUnits(date)} where bookedUnits comes
 * from live active bookings, so cancellations automatically restore inventory and
 * no counter can drift negative.
 */
@Service
@RequiredArgsConstructor
public class HotelAvailabilityService {
    private final HotelRoomAvailabilityRepository availabilityRepository;
    private final HotelBookingRepository bookingRepository;
    private final HotelPricingService pricingService;

    public RoomAvailabilityResponse buildCalendar(HotelRoom room, LocalDate from, LocalDate to) {
        if (from == null) {
            from = LocalDate.now();
        }
        if (to == null) {
            to = from.plusDays(30);
        }
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        Map<LocalDate, HotelRoomAvailability> overrides = overrideMap(room.getId(), from, to.minusDays(1));
        Map<LocalDate, Integer> booked = bookedByDate(room.getId(), from, to);
        LocalDate today = LocalDate.now();

        List<RoomAvailabilityResponse.Day> days = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            HotelRoomAvailability ov = overrides.get(d);
            boolean blocked = ov != null && ov.isBlocked();
            int totalUnits = blocked ? 0 : (ov != null ? ov.getAvailableUnits() : room.getAvailableQuantity());
            int bookedUnits = booked.getOrDefault(d, 0);
            int available = Math.max(0, totalUnits - bookedUnits);
            PriceBreakdownResponse.NightlyRate rate = pricingService.nightlyRateFor(room, d);
            days.add(RoomAvailabilityResponse.Day.builder()
                    .date(d)
                    .totalUnits(totalUnits)
                    .bookedUnits(bookedUnits)
                    .availableUnits(available)
                    .blocked(blocked)
                    .maintenance(blocked && ov != null && ov.getNote() != null && ov.getNote().startsWith("MAINTENANCE"))
                    .past(d.isBefore(today))
                    .price(rate.getRate())
                    .rateType(rate.getRateType())
                    .build());
        }
        return RoomAvailabilityResponse.builder()
                .roomId(room.getId())
                .roomName(room.getName())
                .totalQuantity(room.getAvailableQuantity())
                .from(from)
                .to(to)
                .days(days)
                .build();
    }

    @Transactional
    public void block(HotelRoom room, LocalDate from, LocalDate to, String reason, boolean maintenance) {
        validateNotPast(from);
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        String note = (maintenance ? "MAINTENANCE" : "BLOCKED") + (reason == null || reason.isBlank() ? "" : ": " + reason);
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            final LocalDate date = d;
            int booked = bookedOn(room.getId(), date);
            if (booked > 0) {
                throw new BookingException("Cannot block " + date + ": active bookings exist", HttpStatus.CONFLICT);
            }
            HotelRoomAvailability row = availabilityRepository
                    .findByRoomIdAndDateAndDeletedFalse(room.getId(), date)
                    .orElseGet(() -> HotelRoomAvailability.builder()
                            .roomId(room.getId()).date(date).availableUnits(0).build());
            row.setBlocked(true);
            row.setAvailableUnits(0);
            row.setNote(note);
            availabilityRepository.save(row);
        }
    }

    @Transactional
    public void reopen(HotelRoom room, LocalDate from, LocalDate to) {
        validateNotPast(from);
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        List<HotelRoomAvailability> rows = availabilityRepository
                .findByRoomIdAndDateBetweenAndDeletedFalse(room.getId(), from, to);
        for (HotelRoomAvailability row : rows) {
            row.setBlocked(false);
            row.setAvailableUnits(room.getAvailableQuantity());
            row.setNote(null);
            availabilityRepository.save(row);
        }
    }

    /** Throws if any night in the stay has fewer than {@code rooms} open units. */
    public void ensureAvailable(HotelRoom room, LocalDate checkIn, LocalDate checkOut, int rooms) {
        Map<LocalDate, HotelRoomAvailability> overrides = overrideMap(room.getId(), checkIn, checkOut.minusDays(1));
        Map<LocalDate, Integer> booked = bookedByDate(room.getId(), checkIn, checkOut);
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
            HotelRoomAvailability ov = overrides.get(d);
            if (ov != null && ov.isBlocked()) {
                throw new BookingException("Room is unavailable on " + d, HttpStatus.CONFLICT);
            }
            int totalUnits = ov != null ? ov.getAvailableUnits() : room.getAvailableQuantity();
            int open = totalUnits - booked.getOrDefault(d, 0);
            if (open < rooms) {
                throw new BookingException("Only " + Math.max(0, open) + " room(s) left on " + d, HttpStatus.CONFLICT);
            }
        }
    }

    /** Lowest open count across the stay; used for low-inventory notices. */
    public int minOpenUnits(HotelRoom room, LocalDate checkIn, LocalDate checkOut) {
        Map<LocalDate, HotelRoomAvailability> overrides = overrideMap(room.getId(), checkIn, checkOut.minusDays(1));
        Map<LocalDate, Integer> booked = bookedByDate(room.getId(), checkIn, checkOut);
        int min = Integer.MAX_VALUE;
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
            HotelRoomAvailability ov = overrides.get(d);
            int totalUnits = ov != null ? ov.getAvailableUnits() : room.getAvailableQuantity();
            min = Math.min(min, totalUnits - booked.getOrDefault(d, 0));
        }
        return min == Integer.MAX_VALUE ? room.getAvailableQuantity() : min;
    }

    private Map<LocalDate, HotelRoomAvailability> overrideMap(UUID roomId, LocalDate from, LocalDate to) {
        Map<LocalDate, HotelRoomAvailability> map = new HashMap<>();
        for (HotelRoomAvailability r : availabilityRepository.findByRoomIdAndDateBetweenAndDeletedFalse(roomId, from, to)) {
            map.put(r.getDate(), r);
        }
        return map;
    }

    private Map<LocalDate, Integer> bookedByDate(UUID roomId, LocalDate from, LocalDate toExclusive) {
        Map<LocalDate, Integer> map = new HashMap<>();
        List<HotelBooking> active = bookingRepository.findActiveOverlapping(roomId, from, toExclusive);
        for (HotelBooking b : active) {
            LocalDate start = b.getCheckIn().isBefore(from) ? from : b.getCheckIn();
            LocalDate end = b.getCheckOut().isAfter(toExclusive) ? toExclusive : b.getCheckOut();
            for (LocalDate d = start; d.isBefore(end); d = d.plusDays(1)) {
                map.merge(d, b.getRoomsCount(), Integer::sum);
            }
        }
        return map;
    }

    private int bookedOn(UUID roomId, LocalDate date) {
        return bookedByDate(roomId, date, date.plusDays(1)).getOrDefault(date, 0);
    }

    private void validateNotPast(LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new BookingException("Cannot edit availability for past dates", HttpStatus.BAD_REQUEST);
        }
    }
}
