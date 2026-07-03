package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.CarBookingStatus;
import com.explorenext.booking.enums.CarFleetStatus;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CarDashboardService {
    private final CarRentalOperatorRepository operatorRepository;
    private final CarRepository carRepository;
    private final CarBookingRepository bookingRepository;
    private final PropertyReviewRepository reviewRepository;
    private final CarMapper mapper;

    public CarDashboardResponse dashboard(Partner partner) {
        List<CarRentalOperator> operators = operatorRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId());
        List<CarBooking> bookings = bookingRepository.findByPartnerIdAndDeletedFalse(partner.getId());
        List<Car> fleet = operators.stream()
                .flatMap(o -> carRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(o.getId()).stream())
                .collect(Collectors.toList());

        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        Instant now = Instant.now();

        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal revenueToday = BigDecimal.ZERO;
        long completed = 0, cancelled = 0, activeRentals = 0, lateReturns = 0, maintenanceCount = 0;
        long bookedHours = 0, fleetHours = 0;
        Map<YearMonth, BigDecimal> monthlyRevenue = new TreeMap<>();
        List<CarBooking> upcoming = new ArrayList<>();

        for (CarBooking b : bookings) {
            if (b.getStatus() == CarBookingStatus.RETURNED) {
                completed++;
                revenue = revenue.add(b.getTotalAmount());
                LocalDate d = LocalDate.ofInstant(b.getReturnedAt() != null ? b.getReturnedAt() : b.getCreatedAt(), zone);
                if (d.equals(today)) revenueToday = revenueToday.add(b.getTotalAmount());
                YearMonth ym = YearMonth.from(d);
                monthlyRevenue.merge(ym, b.getTotalAmount(), BigDecimal::add);
            }
            if (b.getStatus() == CarBookingStatus.CANCELLED || b.getStatus() == CarBookingStatus.REFUNDED) cancelled++;
            if (b.getStatus() == CarBookingStatus.PICKED_UP) activeRentals++;
            if (b.getStatus().occupiesCar() && b.getReturnAt().isBefore(now) && b.getStatus() != CarBookingStatus.RETURNED)
                lateReturns++;
            if (b.getStatus() == CarBookingStatus.CONFIRMED && b.getPickupAt().isAfter(now)) upcoming.add(b);
            if (b.getStatus().occupiesCar() && b.getPickupAt() != null && b.getReturnAt() != null) {
                bookedHours += Duration.between(b.getPickupAt(), b.getReturnAt()).toHours();
            }
        }

        for (Car car : fleet) {
            if (car.getStatus() == CarFleetStatus.MAINTENANCE
                    || (car.getMaintenanceUntil() != null && car.getMaintenanceUntil().isAfter(now)))
                maintenanceCount++;
            fleetHours += 24 * 30;
        }

        double utilization = fleetHours == 0 ? 0 : (bookedHours * 100.0 / fleetHours);
        long totalBookings = bookings.size();
        double cancelRate = totalBookings == 0 ? 0 : (cancelled * 100.0 / totalBookings);

        Double avgRating = null;
        long reviewCount = 0;
        List<PropertyReviewResponse> recentReviews = new ArrayList<>();
        for (CarRentalOperator op : operators) {
            Double a = reviewRepository.averageRating(CarOperatorService.PROPERTY_TYPE, op.getId());
            if (a != null) avgRating = avgRating == null ? a : (avgRating + a) / 2;
            reviewCount += reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(CarOperatorService.PROPERTY_TYPE, op.getId());
        }

        List<RevenueSeriesPoint> series = monthlyRevenue.entrySet().stream()
                .map(e -> RevenueSeriesPoint.builder()
                        .label(e.getKey().getMonth().name().substring(0, 3))
                        .revenue(e.getValue())
                        .trips(0L)
                        .build())
                .collect(Collectors.toList());

        upcoming.sort(Comparator.comparing(CarBooking::getPickupAt));

        return CarDashboardResponse.builder()
                .revenue(revenue).revenueToday(revenueToday)
                .utilizationPercent(utilization).cancellationRate(cancelRate)
                .activeRentals(activeRentals).upcomingRentals(upcoming.size())
                .lateReturns(lateReturns).maintenanceCount(maintenanceCount)
                .averageRating(avgRating).reviewCount(reviewCount)
                .completedRentals(completed).cancelledRentals(cancelled)
                .upcoming(upcoming.stream().limit(10).map(mapper::toBooking).collect(Collectors.toList()))
                .revenueSeries(series).recentReviews(recentReviews)
                .build();
    }
}
