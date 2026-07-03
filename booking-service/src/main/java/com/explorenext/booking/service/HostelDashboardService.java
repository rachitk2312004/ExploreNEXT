package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.HostelBookingResponse;
import com.explorenext.booking.dto.response.HostelDashboardResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.entity.Hostel;
import com.explorenext.booking.entity.HostelBooking;
import com.explorenext.booking.entity.HostelDorm;
import com.explorenext.booking.entity.HostelPrivateRoom;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.HostelBookingType;
import com.explorenext.booking.enums.HotelBookingStatus;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/** Partner hostel dashboard KPIs computed from live bookings, beds, and reviews. */
@Service
@RequiredArgsConstructor
public class HostelDashboardService {
    private final HostelRepository hostelRepository;
    private final HostelDormRepository dormRepository;
    private final HostelBedRepository bedRepository;
    private final HostelPrivateRoomRepository privateRoomRepository;
    private final HostelBookingRepository bookingRepository;
    private final PropertyReviewRepository reviewRepository;
    private final HostelMapper mapper;
    private final HotelMapper hotelMapper;

    public HostelDashboardResponse dashboard(Partner partner) {
        List<Hostel> hostels = hostelRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId());
        List<UUID> hostelIds = hostels.stream().map(Hostel::getId).collect(Collectors.toList());
        Map<UUID, String> hostelNames = hostels.stream().collect(Collectors.toMap(Hostel::getId, Hostel::getName));

        long totalBeds = 0;
        long totalPrivateRooms = 0;
        Map<UUID, String> dormNames = new HashMap<>();
        Map<UUID, String> roomNames = new HashMap<>();
        for (UUID hostelId : hostelIds) {
            for (HostelDorm d : dormRepository.findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(hostelId)) {
                dormNames.put(d.getId(), d.getName());
                totalBeds += bedRepository.countByDorm_IdAndDeletedFalse(d.getId());
            }
            for (HostelPrivateRoom r : privateRoomRepository.findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(hostelId)) {
                roomNames.put(r.getId(), r.getName());
                totalPrivateRooms += r.getQuantity();
            }
        }

        List<HostelBooking> all = bookingRepository.findByPartnerIdAndDeletedFalse(partner.getId());
        LocalDate today = LocalDate.now();

        long occupiedBeds = 0;
        long todayCheckIns = 0;
        long todayCheckOuts = 0;
        long cancelled = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        List<HostelBooking> upcoming = new ArrayList<>();
        Map<YearMonth, BigDecimal> monthlyRevenue = new TreeMap<>();
        Map<YearMonth, Long> monthlyBookings = new TreeMap<>();

        for (HostelBooking b : all) {
            int units = b.getBookingType() == HostelBookingType.BED ? b.getBedsCount() : b.getRoomsCount();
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
                if (b.getBookingType() == HostelBookingType.BED
                        && !b.getCheckIn().isAfter(today) && b.getCheckOut().isAfter(today)) {
                    occupiedBeds += b.getBedsCount();
                }
                if (b.getCheckIn().equals(today)) {
                    todayCheckIns += units;
                }
                if (b.getCheckOut().equals(today)) {
                    todayCheckOuts += units;
                }
                if (b.getCheckIn().isAfter(today)) {
                    upcoming.add(b);
                }
            }
        }

        long availableBeds = Math.max(0, totalBeds - occupiedBeds);
        double occupancy = totalBeds == 0 ? 0 : round2((double) occupiedBeds / totalBeds * 100);
        double cancellationRate = all.isEmpty() ? 0 : round2((double) cancelled / all.size() * 100);

        upcoming.sort(Comparator.comparing(HostelBooking::getCheckIn));
        List<HostelBookingResponse> upcomingDto = upcoming.stream().limit(10)
                .map(b -> mapper.toBooking(b, hostelNames.get(b.getHostelId()),
                        b.getDormId() == null ? null : dormNames.get(b.getDormId()),
                        b.getPrivateRoomId() == null ? null : roomNames.get(b.getPrivateRoomId())))
                .collect(Collectors.toList());

        List<PropertyReviewResponse> recentReviews = hostelIds.isEmpty() ? List.of()
                : reviewRepository.findTop20ByPropertyTypeAndPropertyIdInAndDeletedFalseOrderByCreatedAtDesc(
                        HostelService.PROPERTY_TYPE, hostelIds).stream().limit(8).map(hotelMapper::toReview)
                .collect(Collectors.toList());

        List<HostelDashboardResponse.RevenuePoint> series = lastMonths(6).stream()
                .map(ym -> HostelDashboardResponse.RevenuePoint.builder()
                        .label(ym.getMonth().name().substring(0, 3) + " " + ym.getYear())
                        .revenue(monthlyRevenue.getOrDefault(ym, BigDecimal.ZERO))
                        .bookings(monthlyBookings.getOrDefault(ym, 0L))
                        .build())
                .collect(Collectors.toList());

        return HostelDashboardResponse.builder()
                .totalBeds(totalBeds)
                .availableBeds(availableBeds)
                .occupiedBeds(occupiedBeds)
                .occupancyPercent(occupancy)
                .totalPrivateRooms(totalPrivateRooms)
                .todayCheckIns(todayCheckIns)
                .todayCheckOuts(todayCheckOuts)
                .revenue(revenue)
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

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
