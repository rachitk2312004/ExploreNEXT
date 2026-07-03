package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.HouseBookingResponse;
import com.explorenext.booking.dto.response.HouseDashboardResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.entity.House;
import com.explorenext.booking.entity.HouseBooking;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.HotelBookingStatus;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.repository.HouseBookingRepository;
import com.explorenext.booking.repository.PropertyReviewRepository;
import com.explorenext.booking.repository.HouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/** Partner house dashboard KPIs computed from live bookings, calendar, and reviews. */
@Service
@RequiredArgsConstructor
public class HouseDashboardService {
    private final HouseRepository houseRepository;
    private final HouseBookingRepository bookingRepository;
    private final HouseAvailabilityService availabilityService;
    private final PropertyReviewRepository reviewRepository;
    private final HouseMapper mapper;
    private final HotelMapper hotelMapper;

    public HouseDashboardResponse dashboard(Partner partner) {
        List<House> houses = houseRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId());
        List<UUID> houseIds = houses.stream().map(House::getId).collect(Collectors.toList());
        Map<UUID, String> houseNames = houses.stream().collect(Collectors.toMap(House::getId, House::getName));
        long liveProperties = houses.stream().filter(h -> h.getStatus() == PropertyStatus.APPROVED).count();

        LocalDate today = LocalDate.now();
        LocalDate windowEnd = today.plusDays(30);
        long bookedNights = 0;
        for (House h : houses) {
            bookedNights += availabilityService.bookedNights(h, today, windowEnd);
        }
        long totalNights = (long) houses.size() * 30;
        long availableNights = Math.max(0, totalNights - bookedNights);
        double occupancy = totalNights == 0 ? 0 : round2((double) bookedNights / totalNights * 100);

        List<HouseBooking> all = bookingRepository.findByPartnerIdAndDeletedFalse(partner.getId());
        long cancelled = 0;
        long todayCheckIns = 0;
        long todayCheckOuts = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        List<HouseBooking> upcoming = new ArrayList<>();
        List<HouseBooking> cleaningSource = new ArrayList<>();
        Map<YearMonth, BigDecimal> monthlyRevenue = new TreeMap<>();
        Map<YearMonth, Long> monthlyBookings = new TreeMap<>();

        for (HouseBooking b : all) {
            boolean revenueGenerating = b.getStatus() == HotelBookingStatus.CONFIRMED
                    || b.getStatus() == HotelBookingStatus.CHECKED_IN
                    || b.getStatus() == HotelBookingStatus.CHECKED_OUT;
            if (b.getStatus() == HotelBookingStatus.CANCELLED || b.getStatus() == HotelBookingStatus.REFUNDED) {
                cancelled++;
            }
            if (revenueGenerating) {
                revenue = revenue.add(b.getTotalAmount());
                YearMonth ym = YearMonth.from(b.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate());
                monthlyRevenue.merge(ym, b.getTotalAmount(), BigDecimal::add);
                monthlyBookings.merge(ym, 1L, Long::sum);
            }
            if (b.getStatus().isActiveHold()) {
                if (b.getCheckIn().equals(today)) {
                    todayCheckIns++;
                }
                if (b.getCheckOut().equals(today)) {
                    todayCheckOuts++;
                }
                if (b.getCheckIn().isAfter(today)) {
                    upcoming.add(b);
                }
                if (!b.getCheckOut().isBefore(today) && !b.getCheckOut().isAfter(windowEnd)) {
                    cleaningSource.add(b);
                }
            }
        }

        double cancellationRate = all.isEmpty() ? 0 : round2((double) cancelled / all.size() * 100);

        upcoming.sort(Comparator.comparing(HouseBooking::getCheckIn));
        List<HouseBookingResponse> upcomingDto = upcoming.stream().limit(10)
                .map(b -> mapper.toBooking(b, houseNames.get(b.getHouseId())))
                .collect(Collectors.toList());

        cleaningSource.sort(Comparator.comparing(HouseBooking::getCheckOut));
        List<HouseDashboardResponse.CleaningTask> cleaning = cleaningSource.stream().limit(15)
                .map(b -> HouseDashboardResponse.CleaningTask.builder()
                        .bookingId(b.getId())
                        .houseId(b.getHouseId())
                        .houseName(houseNames.get(b.getHouseId()))
                        .date(b.getCheckOut())
                        .guestName(b.getGuestName())
                        .build())
                .collect(Collectors.toList());

        List<PropertyReviewResponse> recentReviews = houseIds.isEmpty() ? List.of()
                : reviewRepository.findTop20ByPropertyTypeAndPropertyIdInAndDeletedFalseOrderByCreatedAtDesc(
                        HouseService.PROPERTY_TYPE, houseIds).stream().limit(8).map(hotelMapper::toReview)
                .collect(Collectors.toList());

        List<HouseDashboardResponse.RevenuePoint> series = lastMonths(6).stream()
                .map(ym -> HouseDashboardResponse.RevenuePoint.builder()
                        .label(ym.getMonth().name().substring(0, 3) + " " + ym.getYear())
                        .revenue(monthlyRevenue.getOrDefault(ym, BigDecimal.ZERO))
                        .bookings(monthlyBookings.getOrDefault(ym, 0L))
                        .build())
                .collect(Collectors.toList());

        return HouseDashboardResponse.builder()
                .totalProperties(houses.size())
                .liveProperties(liveProperties)
                .occupancyPercent(occupancy)
                .bookedNightsNext30(bookedNights)
                .availableNightsNext30(availableNights)
                .revenue(revenue)
                .cancellationRate(cancellationRate)
                .totalBookings(all.size())
                .todayCheckIns(todayCheckIns)
                .todayCheckOuts(todayCheckOuts)
                .upcomingStaysCount(upcoming.size())
                .upcomingStays(upcomingDto)
                .cleaningSchedule(cleaning)
                .recentReviews(recentReviews)
                .revenueSeries(series)
                .build();
    }

    private List<YearMonth> lastMonths(int n) {
        List<YearMonth> months = new ArrayList<>();
        YearMonth current = YearMonth.now();
        for (int i = n - 1; i >= 0; i--) {
            months.add(current.minusMonths(i));
        }
        return months;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
