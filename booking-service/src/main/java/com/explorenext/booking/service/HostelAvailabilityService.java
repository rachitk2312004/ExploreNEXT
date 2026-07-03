package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.HostelBedCalendarResponse;
import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.dto.response.RoomAvailabilityResponse;
import com.explorenext.booking.entity.HostelBed;
import com.explorenext.booking.entity.HostelBedAvailability;
import com.explorenext.booking.entity.HostelBooking;
import com.explorenext.booking.entity.HostelDorm;
import com.explorenext.booking.entity.HostelPrivateRoom;
import com.explorenext.booking.enums.BedStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.HostelBedAvailabilityRepository;
import com.explorenext.booking.repository.HostelBedRepository;
import com.explorenext.booking.repository.HostelBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Per-bed and per-private-room availability + inventory engine. Bed occupancy is
 * tracked as {@code hostel_availability} rows keyed by bed+date (unique), so a
 * bed cannot be double-booked. Private-room availability is derived from active
 * overlapping bookings, so cancellation/expiry restores inventory automatically.
 */
@Service
@RequiredArgsConstructor
public class HostelAvailabilityService {
    private final HostelBedRepository bedRepository;
    private final HostelBedAvailabilityRepository availabilityRepository;
    private final HostelBookingRepository bookingRepository;
    private final HostelPricingService pricingService;
    private final HostelMapper mapper;

    // ── Dorm bed calendar ─────────────────────────────────────────────────────

    public HostelBedCalendarResponse buildDormCalendar(HostelDorm dorm, LocalDate from, LocalDate to) {
        if (from == null) {
            from = LocalDate.now();
        }
        if (to == null) {
            to = from.plusDays(30);
        }
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        List<HostelBed> beds = bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(dorm.getId());
        List<UUID> bedIds = beds.stream().map(HostelBed::getId).collect(Collectors.toList());
        int operationalBeds = (int) beds.stream().filter(b -> b.getStatus() != BedStatus.MAINTENANCE).count();
        int maintenanceBeds = beds.size() - operationalBeds;

        Map<LocalDate, Integer> occupiedByDate = new HashMap<>();
        if (!bedIds.isEmpty()) {
            List<HostelBedAvailability> rows = availabilityRepository
                    .findByBedIdInAndDateBetweenAndDeletedFalse(bedIds, from, to);
            for (HostelBedAvailability r : rows) {
                occupiedByDate.merge(r.getDate(), 1, Integer::sum);
            }
        }
        LocalDate today = LocalDate.now();
        List<HostelBedCalendarResponse.Day> days = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            int occupied = occupiedByDate.getOrDefault(d, 0);
            int available = Math.max(0, operationalBeds - occupied);
            PriceBreakdownResponse.NightlyRate rate = pricingService.nightlyRateForDorm(dorm, d);
            days.add(HostelBedCalendarResponse.Day.builder()
                    .date(d)
                    .totalBeds(beds.size())
                    .bookedBeds(occupied)
                    .maintenanceBeds(maintenanceBeds)
                    .availableBeds(available)
                    .past(d.isBefore(today))
                    .price(rate.getRate())
                    .rateType(rate.getRateType())
                    .build());
        }
        return HostelBedCalendarResponse.builder()
                .dormId(dorm.getId())
                .dormName(dorm.getName())
                .totalBeds(beds.size())
                .from(from)
                .to(to)
                .beds(beds.stream().map(b -> mapper.toBed(b, dorm.getPricePerBed())).collect(Collectors.toList()))
                .days(days)
                .build();
    }

    /** Returns the beds that are free for the entire stay, or throws if fewer than {@code count}. */
    public List<HostelBed> selectAvailableBeds(HostelDorm dorm, LocalDate checkIn, LocalDate checkOut, int count) {
        List<HostelBed> beds = bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(dorm.getId()).stream()
                .filter(b -> b.getStatus() != BedStatus.MAINTENANCE)
                .collect(Collectors.toList());
        if (beds.isEmpty()) {
            throw new BookingException("This dorm has no available beds", HttpStatus.CONFLICT);
        }
        List<UUID> bedIds = beds.stream().map(HostelBed::getId).collect(Collectors.toList());
        Set<UUID> occupied = new HashSet<>();
        for (HostelBedAvailability r : availabilityRepository
                .findByBedIdInAndDateBetweenAndDeletedFalse(bedIds, checkIn, checkOut.minusDays(1))) {
            occupied.add(r.getBedId());
        }
        List<HostelBed> free = beds.stream().filter(b -> !occupied.contains(b.getId())).collect(Collectors.toList());
        if (free.size() < count) {
            throw new BookingException("Only " + free.size() + " bed(s) available for these dates", HttpStatus.CONFLICT);
        }
        return free.subList(0, count);
    }

    public int openBedCount(HostelDorm dorm, LocalDate checkIn, LocalDate checkOut) {
        List<HostelBed> beds = bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(dorm.getId()).stream()
                .filter(b -> b.getStatus() != BedStatus.MAINTENANCE)
                .collect(Collectors.toList());
        if (beds.isEmpty()) {
            return 0;
        }
        List<UUID> bedIds = beds.stream().map(HostelBed::getId).collect(Collectors.toList());
        Set<UUID> occupied = availabilityRepository
                .findByBedIdInAndDateBetweenAndDeletedFalse(bedIds, checkIn, checkOut.minusDays(1)).stream()
                .map(HostelBedAvailability::getBedId).collect(Collectors.toSet());
        return (int) beds.stream().filter(b -> !occupied.contains(b.getId())).count();
    }

    @Transactional
    public void holdBeds(UUID bookingId, List<HostelBed> beds, LocalDate checkIn, LocalDate checkOut) {
        for (HostelBed bed : beds) {
            for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
                availabilityRepository.save(HostelBedAvailability.builder()
                        .bedId(bed.getId())
                        .date(d)
                        .status(BedStatus.RESERVED)
                        .bookingId(bookingId)
                        .build());
            }
        }
    }

    @Transactional
    public void releaseBeds(UUID bookingId) {
        List<HostelBedAvailability> rows = availabilityRepository.findByBookingIdAndDeletedFalse(bookingId);
        availabilityRepository.deleteAll(rows);
    }

    @Transactional
    public void blockDorm(HostelDorm dorm, LocalDate from, LocalDate to, String reason, boolean maintenance) {
        validateNotPast(from);
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        List<HostelBed> beds = bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(dorm.getId());
        for (HostelBed bed : beds) {
            List<HostelBedAvailability> existing = availabilityRepository
                    .findByBedIdAndDateBetweenAndDeletedFalse(bed.getId(), from, to);
            Map<LocalDate, HostelBedAvailability> byDate = existing.stream()
                    .collect(Collectors.toMap(HostelBedAvailability::getDate, r -> r, (a, b) -> a));
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                HostelBedAvailability row = byDate.get(d);
                if (row != null) {
                    if (row.getBookingId() != null) {
                        throw new BookingException("Cannot block " + d + ": a bed is booked", HttpStatus.CONFLICT);
                    }
                    row.setStatus(maintenance ? BedStatus.MAINTENANCE : BedStatus.RESERVED);
                    availabilityRepository.save(row);
                } else {
                    availabilityRepository.save(HostelBedAvailability.builder()
                            .bedId(bed.getId())
                            .date(d)
                            .status(maintenance ? BedStatus.MAINTENANCE : BedStatus.RESERVED)
                            .build());
                }
            }
        }
    }

    @Transactional
    public void reopenDorm(HostelDorm dorm, LocalDate from, LocalDate to) {
        validateNotPast(from);
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        List<HostelBed> beds = bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(dorm.getId());
        List<UUID> bedIds = beds.stream().map(HostelBed::getId).collect(Collectors.toList());
        if (bedIds.isEmpty()) {
            return;
        }
        List<HostelBedAvailability> rows = availabilityRepository
                .findByBedIdInAndDateBetweenAndDeletedFalse(bedIds, from, to).stream()
                .filter(r -> r.getBookingId() == null) // never remove active booking holds
                .collect(Collectors.toList());
        availabilityRepository.deleteAll(rows);
    }

    // ── Private room availability ─────────────────────────────────────────────

    public RoomAvailabilityResponse buildPrivateRoomCalendar(HostelPrivateRoom room, LocalDate from, LocalDate to) {
        if (from == null) {
            from = LocalDate.now();
        }
        if (to == null) {
            to = from.plusDays(30);
        }
        if (to.isBefore(from)) {
            throw new BookingException("Invalid date range", HttpStatus.BAD_REQUEST);
        }
        Map<LocalDate, Integer> booked = bookedByDate(room.getId(), from, to.plusDays(1));
        LocalDate today = LocalDate.now();
        List<RoomAvailabilityResponse.Day> days = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            int bookedUnits = booked.getOrDefault(d, 0);
            int available = Math.max(0, room.getAvailableQuantity() - bookedUnits);
            PriceBreakdownResponse.NightlyRate rate = pricingService.nightlyRateForPrivateRoom(room, d);
            days.add(RoomAvailabilityResponse.Day.builder()
                    .date(d)
                    .totalUnits(room.getAvailableQuantity())
                    .bookedUnits(bookedUnits)
                    .availableUnits(available)
                    .blocked(!room.isActive())
                    .maintenance(false)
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

    public void ensurePrivateRoomAvailable(HostelPrivateRoom room, LocalDate checkIn, LocalDate checkOut, int rooms) {
        Map<LocalDate, Integer> booked = bookedByDate(room.getId(), checkIn, checkOut);
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
            int open = room.getAvailableQuantity() - booked.getOrDefault(d, 0);
            if (open < rooms) {
                throw new BookingException("Only " + Math.max(0, open) + " room(s) left on " + d, HttpStatus.CONFLICT);
            }
        }
    }

    private Map<LocalDate, Integer> bookedByDate(UUID roomId, LocalDate from, LocalDate toExclusive) {
        Map<LocalDate, Integer> map = new HashMap<>();
        List<HostelBooking> active = bookingRepository.findActiveOverlappingPrivateRoom(roomId, from, toExclusive);
        for (HostelBooking b : active) {
            LocalDate start = b.getCheckIn().isBefore(from) ? from : b.getCheckIn();
            LocalDate end = b.getCheckOut().isAfter(toExclusive) ? toExclusive : b.getCheckOut();
            for (LocalDate d = start; d.isBefore(end); d = d.plusDays(1)) {
                map.merge(d, b.getRoomsCount(), Integer::sum);
            }
        }
        return map;
    }

    private void validateNotPast(LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new BookingException("Cannot edit availability for past dates", HttpStatus.BAD_REQUEST);
        }
    }
}
