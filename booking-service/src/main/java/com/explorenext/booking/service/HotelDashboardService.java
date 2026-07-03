package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.HotelBookingResponse;
import com.explorenext.booking.dto.response.HotelDashboardResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.entity.Hotel;
import com.explorenext.booking.entity.HotelBooking;
import com.explorenext.booking.entity.HotelRoom;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.HotelBookingStatus;
import com.explorenext.booking.repository.HotelBookingRepository;
import com.explorenext.booking.repository.HotelRepository;
import com.explorenext.booking.repository.HotelRoomRepository;
import com.explorenext.booking.repository.PropertyReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/** Partner hotel dashboard KPIs computed from live bookings, rooms, and reviews. */
@Service
@RequiredArgsConstructor
public class HotelDashboardService {
    private final HotelRepository hotelRepository;
    private final HotelRoomRepository roomRepository;
    private final HotelBookingRepository bookingRepository;
    private final PropertyReviewRepository reviewRepository;
    private final HotelMapper mapper;

    public HotelDashboardResponse dashboard(Partner partner) {
        List<Hotel> hotels = hotelRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId());
        List<UUID> hotelIds = hotels.stream().map(Hotel::getId).collect(Collectors.toList());

        Map<UUID, HotelRoom> roomsById = new HashMap<>();
        long totalRooms = 0;
        for (UUID hotelId : hotelIds) {
            for (HotelRoom r : roomRepository.findByHotel_IdAndActiveTrueAndDeletedFalseOrderByCreatedAtAsc(hotelId)) {
                roomsById.put(r.getId(), r);
                totalRooms += r.getQuantity();
            }
        }

        List<HotelBooking> all = bookingRepository.findByPartnerIdAndDeletedFalse(partner.getId());
        LocalDate today = LocalDate.now();

        long occupiedRooms = 0;
        long todayCheckIns = 0;
        long todayCheckOuts = 0;
        long cancelled = 0;
        long revenueRoomNights = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        List<HotelBooking> upcoming = new ArrayList<>();
        Map<YearMonth, BigDecimal> monthlyRevenue = new TreeMap<>();
        Map<YearMonth, Long> monthlyBookings = new TreeMap<>();

        for (HotelBooking b : all) {
            boolean revenueGenerating = b.getStatus() == HotelBookingStatus.CONFIRMED
                    || b.getStatus() == HotelBookingStatus.CHECKED_IN
                    || b.getStatus() == HotelBookingStatus.CHECKED_OUT;
            if (b.getStatus() == HotelBookingStatus.CANCELLED || b.getStatus() == HotelBookingStatus.REFUNDED) {
                cancelled++;
            }
            if (revenueGenerating) {
                revenue = revenue.add(b.getTotalAmount());
                revenueRoomNights += (long) b.getNights() * b.getRoomsCount();
                YearMonth ym = YearMonth.from(b.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate());
                monthlyRevenue.merge(ym, b.getTotalAmount(), BigDecimal::add);
                monthlyBookings.merge(ym, 1L, Long::sum);
            }
            if (b.getStatus().isActiveHold()) {
                if (!b.getCheckIn().isAfter(today) && b.getCheckOut().isAfter(today)) {
                    occupiedRooms += b.getRoomsCount();
                }
                if (b.getCheckIn().equals(today)) {
                    todayCheckIns += b.getRoomsCount();
                }
                if (b.getCheckOut().equals(today)) {
                    todayCheckOuts += b.getRoomsCount();
                }
                if (b.getCheckIn().isAfter(today)) {
                    upcoming.add(b);
                }
            }
        }

        long availableRooms = Math.max(0, totalRooms - occupiedRooms);
        double occupancy = totalRooms == 0 ? 0 : round2((double) occupiedRooms / totalRooms * 100);
        double cancellationRate = all.isEmpty() ? 0 : round2((double) cancelled / all.size() * 100);

        BigDecimal adr = revenueRoomNights == 0 ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(revenueRoomNights), 2, RoundingMode.HALF_UP);
        // RevPAR over a 30-day window of available room-nights.
        long availableRoomNights = totalRooms * 30;
        BigDecimal revPar = availableRoomNights == 0 ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(availableRoomNights), 2, RoundingMode.HALF_UP);

        upcoming.sort(Comparator.comparing(HotelBooking::getCheckIn));
        List<HotelBookingResponse> upcomingDto = upcoming.stream().limit(10)
                .map(b -> mapper.toBooking(b, hotelName(hotels, b.getHotelId()), roomName(roomsById, b.getRoomId())))
                .collect(Collectors.toList());

        List<PropertyReviewResponse> recentReviews = hotelIds.isEmpty() ? List.of()
                : reviewRepository.findTop20ByPropertyTypeAndPropertyIdInAndDeletedFalseOrderByCreatedAtDesc(
                        HotelService.PROPERTY_TYPE, hotelIds).stream().limit(8).map(mapper::toReview)
                .collect(Collectors.toList());

        List<HotelDashboardResponse.RevenuePoint> series = lastMonths(6).stream()
                .map(ym -> HotelDashboardResponse.RevenuePoint.builder()
                        .label(ym.getMonth().name().substring(0, 3) + " " + ym.getYear())
                        .revenue(monthlyRevenue.getOrDefault(ym, BigDecimal.ZERO))
                        .bookings(monthlyBookings.getOrDefault(ym, 0L))
                        .build())
                .collect(Collectors.toList());

        return HotelDashboardResponse.builder()
                .totalRooms(totalRooms)
                .availableRooms(availableRooms)
                .occupiedRooms(occupiedRooms)
                .occupancyPercent(occupancy)
                .todayCheckIns(todayCheckIns)
                .todayCheckOuts(todayCheckOuts)
                .revenue(revenue)
                .adr(adr)
                .revPar(revPar)
                .cancellationRate(cancellationRate)
                .totalBookings(all.size())
                .upcomingBookingsCount(upcoming.size())
                .upcomingBookings(upcomingDto)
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

    private String hotelName(List<Hotel> hotels, UUID id) {
        return hotels.stream().filter(h -> h.getId().equals(id)).map(Hotel::getName).findFirst().orElse(null);
    }

    private String roomName(Map<UUID, HotelRoom> rooms, UUID id) {
        HotelRoom r = rooms.get(id);
        return r == null ? null : r.getName();
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
