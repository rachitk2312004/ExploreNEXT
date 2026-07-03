package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.dto.response.TaxiBookingResponse;
import com.explorenext.booking.dto.response.TaxiDashboardResponse;
import com.explorenext.booking.entity.Driver;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.TaxiBooking;
import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.entity.Vehicle;
import com.explorenext.booking.enums.RideStatus;
import com.explorenext.booking.enums.VehicleStatus;
import com.explorenext.booking.repository.DriverRepository;
import com.explorenext.booking.repository.PropertyReviewRepository;
import com.explorenext.booking.repository.TaxiBookingRepository;
import com.explorenext.booking.repository.TaxiOperatorRepository;
import com.explorenext.booking.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/** Partner taxi dashboard KPIs computed from live rides, fleet, and reviews. */
@Service
@RequiredArgsConstructor
public class TaxiDashboardService {
    private static final Set<RideStatus> OCCUPYING = EnumSet.of(
            RideStatus.ACCEPTED, RideStatus.DRIVER_ASSIGNED, RideStatus.DRIVER_ARRIVING, RideStatus.RIDE_STARTED);

    private final TaxiOperatorRepository operatorRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final TaxiBookingRepository bookingRepository;
    private final PropertyReviewRepository reviewRepository;
    private final TaxiMapper mapper;
    private final HotelMapper hotelMapper;

    public TaxiDashboardResponse dashboard(Partner partner) {
        List<TaxiOperator> operators = operatorRepository
                .findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId());
        List<UUID> operatorIds = operators.stream().map(TaxiOperator::getId).collect(Collectors.toList());
        Map<UUID, String> operatorNames = operators.stream()
                .collect(Collectors.toMap(TaxiOperator::getId, TaxiOperator::getName));

        List<Vehicle> vehicles = new ArrayList<>();
        List<Driver> drivers = new ArrayList<>();
        for (TaxiOperator op : operators) {
            vehicles.addAll(vehicleRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(op.getId()));
            drivers.addAll(driverRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(op.getId()));
        }
        long activeVehicles = vehicles.stream().filter(v -> v.getStatus() == VehicleStatus.ACTIVE).count();
        long availableDrivers = drivers.stream().filter(d -> d.isAvailable() && d.isActive()).count();

        List<TaxiBooking> all = bookingRepository.findByPartnerIdAndDeletedFalse(partner.getId());
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);

        long tripsToday = 0;
        long cancelled = 0;
        long completed = 0;
        long inProgress = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal revenueToday = BigDecimal.ZERO;
        Set<UUID> occupiedVehicles = new HashSet<>();
        Set<UUID> occupiedDrivers = new HashSet<>();
        List<TaxiBooking> upcoming = new ArrayList<>();
        Map<YearMonth, BigDecimal> monthlyRevenue = new TreeMap<>();
        Map<YearMonth, Long> monthlyTrips = new TreeMap<>();
        Instant now = Instant.now();

        for (TaxiBooking b : all) {
            LocalDate scheduledDate = LocalDate.ofInstant(b.getScheduledAt(), zone);
            if (scheduledDate.equals(today)) {
                tripsToday++;
            }
            switch (b.getStatus()) {
                case CANCELLED, REFUNDED -> cancelled++;
                case RIDE_COMPLETED -> {
                    completed++;
                    revenue = revenue.add(nz(b.getTotalAmount()));
                    LocalDate completedDate = b.getCompletedAt() == null ? scheduledDate
                            : LocalDate.ofInstant(b.getCompletedAt(), zone);
                    if (completedDate.equals(today)) {
                        revenueToday = revenueToday.add(nz(b.getTotalAmount()));
                    }
                    YearMonth ym = YearMonth.from(completedDate);
                    monthlyRevenue.merge(ym, nz(b.getTotalAmount()), BigDecimal::add);
                    monthlyTrips.merge(ym, 1L, Long::sum);
                }
                case RIDE_STARTED -> inProgress++;
                default -> { }
            }
            if (OCCUPYING.contains(b.getStatus())) {
                if (b.getVehicleId() != null) {
                    occupiedVehicles.add(b.getVehicleId());
                }
                if (b.getDriverId() != null) {
                    occupiedDrivers.add(b.getDriverId());
                }
            }
            boolean futureActive = !b.getStatus().isTerminated() && b.getScheduledAt().isAfter(now);
            if (futureActive) {
                upcoming.add(b);
            }
        }

        double cancellationRate = all.isEmpty() ? 0 : round2((double) cancelled / all.size() * 100);
        double vehicleUtilization = activeVehicles == 0 ? 0
                : round2((double) occupiedVehicles.size() / activeVehicles * 100);
        double driverUtilization = drivers.isEmpty() ? 0
                : round2((double) occupiedDrivers.size() / drivers.size() * 100);

        upcoming.sort(Comparator.comparing(TaxiBooking::getScheduledAt));
        List<TaxiBookingResponse> upcomingDto = upcoming.stream().limit(10)
                .map(b -> mapper.toBooking(b, operatorNames.get(b.getOperatorId()),
                        resolveVehicle(vehicles, b.getVehicleId()), resolveDriver(drivers, b.getDriverId())))
                .collect(Collectors.toList());

        double[] ratingAgg = ratingAggregate(operatorIds);
        Double avgRating = ratingAgg[1] == 0 ? null : round2(ratingAgg[0] / ratingAgg[1]);
        long reviewCount = (long) ratingAgg[1];

        List<PropertyReviewResponse> recentReviews = operatorIds.isEmpty() ? List.of()
                : reviewRepository.findTop20ByPropertyTypeAndPropertyIdInAndDeletedFalseOrderByCreatedAtDesc(
                        TaxiOperatorService.PROPERTY_TYPE, operatorIds).stream().limit(8)
                .map(hotelMapper::toReview).collect(Collectors.toList());

        List<TaxiDashboardResponse.RevenuePoint> series = lastMonths(6).stream()
                .map(ym -> TaxiDashboardResponse.RevenuePoint.builder()
                        .label(ym.getMonth().name().substring(0, 3) + " " + ym.getYear())
                        .revenue(monthlyRevenue.getOrDefault(ym, BigDecimal.ZERO))
                        .trips(monthlyTrips.getOrDefault(ym, 0L))
                        .build())
                .collect(Collectors.toList());

        return TaxiDashboardResponse.builder()
                .totalVehicles(vehicles.size())
                .activeVehicles(activeVehicles)
                .totalDrivers(drivers.size())
                .availableDrivers(availableDrivers)
                .tripsToday(tripsToday)
                .upcomingTrips(upcoming.size())
                .cancelledTrips(cancelled)
                .completedTrips(completed)
                .inProgressTrips(inProgress)
                .revenue(revenue)
                .revenueToday(revenueToday)
                .vehicleUtilization(vehicleUtilization)
                .driverUtilization(driverUtilization)
                .cancellationRate(cancellationRate)
                .averageRating(avgRating)
                .reviewCount(reviewCount)
                .upcoming(upcomingDto)
                .recentReviews(recentReviews)
                .revenueSeries(series)
                .build();
    }

    private double[] ratingAggregate(List<UUID> operatorIds) {
        double weightedSum = 0;
        double count = 0;
        for (UUID id : operatorIds) {
            Double avg = reviewRepository.averageRating(TaxiOperatorService.PROPERTY_TYPE, id);
            long c = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(
                    TaxiOperatorService.PROPERTY_TYPE, id);
            if (avg != null && c > 0) {
                weightedSum += avg * c;
                count += c;
            }
        }
        return new double[]{weightedSum, count};
    }

    private Vehicle resolveVehicle(List<Vehicle> vehicles, UUID id) {
        if (id == null) {
            return null;
        }
        return vehicles.stream().filter(v -> v.getId().equals(id)).findFirst().orElse(null);
    }

    private Driver resolveDriver(List<Driver> drivers, UUID id) {
        if (id == null) {
            return null;
        }
        return drivers.stream().filter(d -> d.getId().equals(id)).findFirst().orElse(null);
    }

    private List<YearMonth> lastMonths(int n) {
        List<YearMonth> months = new ArrayList<>();
        YearMonth current = YearMonth.now();
        for (int i = n - 1; i >= 0; i--) {
            months.add(current.minusMonths(i));
        }
        return months;
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
