package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.PartnerCalendarEventResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.*;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Aggregates partner-owned schedule data across verticals for a date window.
 * Stay nights use half-open {@code [checkIn, checkOut)}. Timed events overlap the
 * Instant window derived from the partner zone (Asia/Kolkata).
 */
@Service
@RequiredArgsConstructor
public class PartnerCalendarService {

    public static final ZoneId PARTNER_ZONE = ZoneId.of("Asia/Kolkata");
    private static final Duration DEFAULT_TAXI_DURATION = Duration.ofHours(1);
    private static final int MAX_RANGE_DAYS = 92;

    private final HotelBookingRepository hotelBookingRepository;
    private final HostelBookingRepository hostelBookingRepository;
    private final HouseBookingRepository houseBookingRepository;
    private final BikeBookingRepository bikeBookingRepository;
    private final CarBookingRepository carBookingRepository;
    private final TaxiBookingRepository taxiBookingRepository;
    private final BusTripRepository busTripRepository;

    @Transactional(readOnly = true)
    public List<PartnerCalendarEventResponse> events(Partner partner, LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new BookingException("from and to dates are required", HttpStatus.BAD_REQUEST);
        }
        if (!to.isAfter(from)) {
            throw new BookingException("to must be after from", HttpStatus.BAD_REQUEST);
        }
        if (java.time.temporal.ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
            throw new BookingException("Date range cannot exceed " + MAX_RANGE_DAYS + " days", HttpStatus.BAD_REQUEST);
        }

        UUID partnerId = partner.getId();
        Instant windowStart = from.atStartOfDay(PARTNER_ZONE).toInstant();
        Instant windowEnd = to.atStartOfDay(PARTNER_ZONE).toInstant();

        List<PartnerCalendarEventResponse> events = new ArrayList<>();
        events.addAll(mapStayHotels(partnerId, from, to));
        events.addAll(mapStayHostels(partnerId, from, to));
        events.addAll(mapStayHouses(partnerId, from, to));
        events.addAll(mapBike(partnerId, windowStart, windowEnd));
        events.addAll(mapCar(partnerId, windowStart, windowEnd));
        events.addAll(mapTaxi(partnerId, windowStart, windowEnd));
        events.addAll(mapBusTrips(partnerId, windowStart, windowEnd));

        events.sort(Comparator
                .comparing((PartnerCalendarEventResponse e) ->
                        e.getStartAt() != null ? e.getStartAt()
                                : e.getStartDate().atStartOfDay(PARTNER_ZONE).toInstant())
                .thenComparing(PartnerCalendarEventResponse::getId));
        return events;
    }

    private List<PartnerCalendarEventResponse> mapStayHotels(UUID partnerId, LocalDate from, LocalDate to) {
        return hotelBookingRepository.findPartnerOverlapping(partnerId, from, to).stream()
                .filter(b -> isActiveStay(b.getStatus().name()))
                .map(b -> PartnerCalendarEventResponse.builder()
                        .id("HOTEL:" + b.getId())
                        .vertical("HOTEL")
                        .title("Hotel stay · " + b.getStatus().name())
                        .status(b.getStatus().name())
                        .allDay(true)
                        .startDate(b.getCheckIn())
                        .endDate(b.getCheckOut())
                        .bookingId(b.getId())
                        .resourceId(b.getHotelId())
                        .resourceName("Hotel")
                        .href("/partner/hotels/" + b.getHotelId())
                        .build())
                .toList();
    }

    private List<PartnerCalendarEventResponse> mapStayHostels(UUID partnerId, LocalDate from, LocalDate to) {
        return hostelBookingRepository.findPartnerOverlapping(partnerId, from, to).stream()
                .filter(b -> isActiveStay(b.getStatus().name()))
                .map(b -> PartnerCalendarEventResponse.builder()
                        .id("HOSTEL:" + b.getId())
                        .vertical("HOSTEL")
                        .title("Hostel stay · " + b.getStatus().name())
                        .status(b.getStatus().name())
                        .allDay(true)
                        .startDate(b.getCheckIn())
                        .endDate(b.getCheckOut())
                        .bookingId(b.getId())
                        .resourceId(b.getHostelId())
                        .resourceName("Hostel")
                        .href("/partner/hostels/" + b.getHostelId())
                        .build())
                .toList();
    }

    private List<PartnerCalendarEventResponse> mapStayHouses(UUID partnerId, LocalDate from, LocalDate to) {
        return houseBookingRepository.findPartnerOverlapping(partnerId, from, to).stream()
                .filter(b -> isActiveStay(b.getStatus().name()))
                .map(b -> PartnerCalendarEventResponse.builder()
                        .id("HOUSE:" + b.getId())
                        .vertical("HOUSE")
                        .title("Homestay · " + b.getStatus().name())
                        .status(b.getStatus().name())
                        .allDay(true)
                        .startDate(b.getCheckIn())
                        .endDate(b.getCheckOut())
                        .bookingId(b.getId())
                        .resourceId(b.getHouseId())
                        .resourceName("Homestay")
                        .href("/partner/houses/" + b.getHouseId())
                        .build())
                .toList();
    }

    private List<PartnerCalendarEventResponse> mapBike(UUID partnerId, Instant from, Instant to) {
        return bikeBookingRepository.findPartnerOverlapping(partnerId, from, to).stream()
                .filter(b -> isActiveRental(b.getStatus().name()))
                .map(b -> PartnerCalendarEventResponse.builder()
                        .id("BIKE:" + b.getId())
                        .vertical("BIKE")
                        .title("Bike rental · " + b.getStatus().name())
                        .status(b.getStatus().name())
                        .allDay(false)
                        .startAt(b.getPickupAt())
                        .endAt(b.getReturnAt())
                        .bookingId(b.getId())
                        .resourceId(b.getOperator() != null ? b.getOperator().getId() : null)
                        .resourceName("Bike")
                        .href(b.getOperator() != null
                                ? "/partner/bikes/" + b.getOperator().getId()
                                : "/partner/bikes")
                        .build())
                .toList();
    }

    private List<PartnerCalendarEventResponse> mapCar(UUID partnerId, Instant from, Instant to) {
        return carBookingRepository.findPartnerOverlapping(partnerId, from, to).stream()
                .filter(b -> isActiveRental(b.getStatus().name()))
                .map(b -> PartnerCalendarEventResponse.builder()
                        .id("CAR:" + b.getId())
                        .vertical("CAR")
                        .title("Car rental · " + b.getStatus().name())
                        .status(b.getStatus().name())
                        .allDay(false)
                        .startAt(b.getPickupAt())
                        .endAt(b.getReturnAt())
                        .bookingId(b.getId())
                        .resourceId(b.getOperator() != null ? b.getOperator().getId() : null)
                        .resourceName("Car")
                        .href(b.getOperator() != null
                                ? "/partner/cars/" + b.getOperator().getId()
                                : "/partner/cars")
                        .build())
                .toList();
    }

    private List<PartnerCalendarEventResponse> mapTaxi(UUID partnerId, Instant from, Instant to) {
        return taxiBookingRepository.findPartnerOverlapping(partnerId, from, to).stream()
                .filter(b -> isActiveTaxi(b.getStatus().name()))
                .map(b -> {
                    Instant start = b.getScheduledAt();
                    Duration dur = b.getEstimatedDurationMinutes() != null && b.getEstimatedDurationMinutes() > 0
                            ? Duration.ofMinutes(b.getEstimatedDurationMinutes())
                            : DEFAULT_TAXI_DURATION;
                    return PartnerCalendarEventResponse.builder()
                            .id("TAXI:" + b.getId())
                            .vertical("TAXI")
                            .title("Taxi · " + b.getStatus().name())
                            .status(b.getStatus().name())
                            .allDay(false)
                            .startAt(start)
                            .endAt(start.plus(dur))
                            .bookingId(b.getId())
                            .resourceId(b.getOperatorId())
                            .resourceName("Taxi")
                            .href("/partner/taxis/" + b.getOperatorId())
                            .build();
                })
                .toList();
    }

    private List<PartnerCalendarEventResponse> mapBusTrips(UUID partnerId, Instant from, Instant to) {
        return busTripRepository.findPartnerOverlapping(partnerId, from, to).stream()
                .filter(t -> t.getStatus() != BusTripStatus.CANCELLED)
                .map(t -> {
                    String routeLabel = "Bus trip";
                    try {
                        if (t.getRoute() != null) {
                            routeLabel = t.getRoute().getOrigin() + " → " + t.getRoute().getDestination();
                        }
                    } catch (Exception ignored) {
                        // lazy load failure — keep generic title
                    }
                    return PartnerCalendarEventResponse.builder()
                            .id("BUS_TRIP:" + t.getId())
                            .vertical("BUS_TRIP")
                            .title(routeLabel + " · " + t.getStatus().name())
                            .status(t.getStatus().name())
                            .allDay(false)
                            .startAt(t.getDepartureAt())
                            .endAt(t.getArrivalAt())
                            .tripId(t.getId())
                            .resourceId(t.getOperator() != null ? t.getOperator().getId() : null)
                            .resourceName("Bus")
                            .href(t.getOperator() != null
                                    ? "/partner/buses/" + t.getOperator().getId()
                                    : "/partner/buses")
                            .build();
                })
                .toList();
    }

    private static boolean isActiveStay(String status) {
        return !"CANCELLED".equals(status) && !"REFUNDED".equals(status) && !"NO_SHOW".equals(status);
    }

    private static boolean isActiveRental(String status) {
        return !"CANCELLED".equals(status) && !"REFUNDED".equals(status);
    }

    private static boolean isActiveTaxi(String status) {
        return !"CANCELLED".equals(status) && !"REFUNDED".equals(status);
    }
}
