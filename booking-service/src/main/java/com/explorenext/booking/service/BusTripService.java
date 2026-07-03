package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.BusTripUpsertRequest;
import com.explorenext.booking.dto.request.RecurringTripRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.*;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.BusBookingSeatRepository;
import com.explorenext.booking.repository.BusTripRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusTripService {
    private final BusTripRepository tripRepository;
    private final BusBookingSeatRepository seatRepo;
    private final BusOperatorService operatorService;
    private final BusFleetService fleetService;
    private final BusRouteService routeService;
    private final BusMapper mapper;
    private final BusSeatLayoutHelper seatLayoutHelper;
    private final ObjectMapper objectMapper;

    public List<BusTripResponse> listForOperator(Partner partner, UUID operatorId) {
        operatorService.requireOwned(partner, operatorId);
        return tripRepository.findByOperator_IdAndDeletedFalseOrderByDepartureAtDesc(operatorId)
                .stream().map(mapper::toTrip).collect(Collectors.toList());
    }

    @Transactional
    public List<BusTripResponse> create(Partner partner, UUID operatorId, BusTripUpsertRequest req) {
        BusOperator op = operatorService.requireOwned(partner, operatorId);
        BusRoute route = routeService.requireRoute(partner, operatorId, req.getRouteId());
        Bus bus = fleetService.requireBus(partner, operatorId, req.getBusId());
        assertNoBusConflict(bus.getId(), req.getDepartureAt(), req.getArrivalAt(), null);

        if (req.getRecurring() != null && req.getRecurring().getDaysOfWeek() != null
                && !req.getRecurring().getDaysOfWeek().isEmpty()) {
            return generateRecurring(partner, op, route, bus, req);
        }
        BusTrip trip = buildTrip(op, partner, route, bus, req);
        return List.of(mapper.toTrip(tripRepository.save(trip)));
    }

    @Transactional
    public BusTripResponse cancel(Partner partner, UUID operatorId, UUID tripId) {
        BusTrip trip = requireTrip(partner, operatorId, tripId);
        if (trip.getStatus() == BusTripStatus.COMPLETED) {
            throw new BookingException("Cannot cancel a completed trip", HttpStatus.BAD_REQUEST);
        }
        trip.setStatus(BusTripStatus.CANCELLED);
        trip.setCancelledAt(Instant.now());
        return mapper.toTrip(tripRepository.save(trip));
    }

    public BusTripDetailResponse getTripDetail(UUID tripId) {
        BusTrip trip = tripRepository.findById(tripId)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new BookingException("Trip not found", HttpStatus.NOT_FOUND));
        Set<String> booked = new HashSet<>(seatRepo.findBookedSeatNumbers(tripId));
        List<SeatDefinitionResponse> seats = seatLayoutHelper.parse(trip.getBus().getSeatLayoutJson(), booked);
        return BusTripDetailResponse.builder()
                .trip(mapper.toTrip(trip))
                .seats(seats)
                .bookedSeatNumbers(new ArrayList<>(booked))
                .build();
    }

    public BusTrip requireTrip(Partner partner, UUID operatorId, UUID tripId) {
        operatorService.requireOwned(partner, operatorId);
        return tripRepository.findByIdAndOperator_IdAndDeletedFalse(tripId, operatorId)
                .orElseThrow(() -> new BookingException("Trip not found", HttpStatus.NOT_FOUND));
    }

    public BusTrip requireBookableTrip(UUID tripId) {
        BusTrip trip = tripRepository.findByIdForUpdate(tripId)
                .orElseThrow(() -> new BookingException("Trip not found", HttpStatus.NOT_FOUND));
        if (!trip.getStatus().bookable()) {
            throw new BookingException("Trip is not available for booking", HttpStatus.CONFLICT);
        }
        if (trip.getOperator().getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Operator is not approved", HttpStatus.BAD_REQUEST);
        }
        if (trip.getDepartureAt().isBefore(Instant.now())) {
            throw new BookingException("Trip has already departed", HttpStatus.BAD_REQUEST);
        }
        return trip;
    }

    private BusTrip buildTrip(BusOperator op, Partner partner, BusRoute route, Bus bus, BusTripUpsertRequest req) {
        int total = bus.getCapacity();
        return BusTrip.builder()
                .route(route)
                .bus(bus)
                .operator(op)
                .partnerId(partner.getId())
                .departureAt(req.getDepartureAt())
                .arrivalAt(req.getArrivalAt())
                .baseFare(req.getBaseFare() != null ? req.getBaseFare() : op.getBaseFare())
                .sleeperFare(req.getSleeperFare())
                .seaterFare(req.getSeaterFare())
                .totalSeats(total)
                .availableSeats(total)
                .status(BusTripStatus.SCHEDULED)
                .build();
    }

    private List<BusTripResponse> generateRecurring(Partner partner, BusOperator op, BusRoute route,
                                                    Bus bus, BusTripUpsertRequest req) {
        RecurringTripRequest rec = req.getRecurring();
        UUID groupId = UUID.randomUUID();
        String ruleJson;
        try {
            ruleJson = objectMapper.writeValueAsString(rec);
        } catch (Exception e) {
            throw new BookingException("Invalid recurring rule", HttpStatus.BAD_REQUEST);
        }
        LocalDate until = rec.getUntilDate() != null ? rec.getUntilDate() : LocalDate.now().plusWeeks(4);
        LocalDate start = req.getDepartureAt().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalTime depTime = req.getDepartureAt().atZone(ZoneId.systemDefault()).toLocalTime();
        Duration duration = Duration.between(req.getDepartureAt(), req.getArrivalAt());
        Set<Integer> days = new HashSet<>(rec.getDaysOfWeek());
        List<BusTrip> created = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(until); d = d.plusDays(1)) {
            int dow = d.getDayOfWeek().getValue();
            if (!days.contains(dow)) continue;
            Instant dep = d.atTime(depTime).atZone(ZoneId.systemDefault()).toInstant();
            Instant arr = dep.plus(duration);
            assertNoBusConflict(bus.getId(), dep, arr, null);
            BusTrip trip = buildTrip(op, partner, route, bus, BusTripUpsertRequest.builder()
                    .routeId(req.getRouteId())
                    .busId(req.getBusId())
                    .departureAt(dep)
                    .arrivalAt(arr)
                    .baseFare(req.getBaseFare())
                    .sleeperFare(req.getSleeperFare())
                    .seaterFare(req.getSeaterFare())
                    .build());
            trip.setRecurringGroupId(groupId);
            trip.setRecurringRule(ruleJson);
            created.add(tripRepository.save(trip));
        }
        if (created.isEmpty()) {
            throw new BookingException("No trips generated for recurring schedule", HttpStatus.BAD_REQUEST);
        }
        return created.stream().map(mapper::toTrip).collect(Collectors.toList());
    }

    private void assertNoBusConflict(UUID busId, Instant dep, Instant arr, UUID excludeId) {
        List<BusTrip> conflicts = tripRepository.findBusConflicts(busId, dep, arr, excludeId);
        if (!conflicts.isEmpty()) {
            throw new BookingException("Bus is already scheduled for another trip in this window", HttpStatus.CONFLICT);
        }
    }
}
