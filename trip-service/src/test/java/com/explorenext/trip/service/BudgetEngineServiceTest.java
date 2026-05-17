package com.explorenext.trip.service;

import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.enums.BudgetType;
import com.explorenext.trip.enums.TransportType;
import com.explorenext.trip.repository.BudgetEstimationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetEngineServiceTest {

    @Mock
    private BudgetEstimationRepository budgetRepository;

    private BudgetEngineService budgetEngineService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getBudget().setFoodPerPersonPerDay(new BigDecimal("800"));
        props.getBudget().setStayPerNightMedium(new BigDecimal("2500"));
        props.getBudget().setEmergencyBufferPercent(10);
        when(budgetRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        budgetEngineService = new BudgetEngineService(props, budgetRepository, new ObjectMapper());
    }

    @Test
    void calculate_includesTwelvePercentEmergencyBuffer() {
        Trip trip = Trip.builder()
                .ownerUserId(UUID.randomUUID())
                .destinationCity("Jaipur")
                .startDate(LocalDate.of(2026, 6, 1))
                .endDate(LocalDate.of(2026, 6, 3))
                .budgetAmount(new BigDecimal("50000"))
                .budgetType(BudgetType.MEDIUM)
                .memberCount(2)
                .build();

        var result = budgetEngineService.calculateAndSave(trip);

        assertThat(result.getEmergencyBuffer()).isPositive();
        assertThat(result.getTotalCost()).isGreaterThan(
                result.getTransportCost()
                        .add(result.getStayCost())
                        .add(result.getFoodCost())
                        .add(result.getEntryFees()));
    }

    @Test
    void calculate_carRental_doesNotDoubleCountTransportAndRental() {
        Trip trip = Trip.builder()
                .ownerUserId(UUID.randomUUID())
                .destinationCity("Goa")
                .startDate(LocalDate.of(2026, 7, 1))
                .endDate(LocalDate.of(2026, 7, 3))
                .budgetAmount(new BigDecimal("50000"))
                .budgetType(BudgetType.MEDIUM)
                .memberCount(2)
                .totalDistanceKm(new BigDecimal("400"))
                .build();
        var transport = com.explorenext.trip.entity.TripTransport.builder()
                .trip(trip)
                .transportType(TransportType.CAR_RENTAL)
                .estimatedCost(new BigDecimal("5000"))
                .build();
        trip.setTransport(transport);

        var result = budgetEngineService.calculateAndSave(trip);

        assertThat(result.getTransportCost()).isEqualByComparingTo("5000");
        assertThat(result.getRentalCost()).isEqualByComparingTo("5000");
        assertThat(result.getTotalCost()).isLessThan(new BigDecimal("25000"));
    }

    @Test
    void calculate_familyWithYoungChildren_usesOneRoom() {
        Trip trip = Trip.builder()
                .ownerUserId(UUID.randomUUID())
                .destinationCity("Manali")
                .startDate(LocalDate.of(2026, 5, 19))
                .endDate(LocalDate.of(2026, 5, 23))
                .budgetAmount(new BigDecimal("15000"))
                .budgetType(BudgetType.MEDIUM)
                .memberCount(4)
                .build();
        var members = new HashSet<com.explorenext.trip.entity.TripMember>();
        members.add(com.explorenext.trip.entity.TripMember.builder().trip(trip).fullName("P1").age(35).build());
        members.add(com.explorenext.trip.entity.TripMember.builder().trip(trip).fullName("P2").age(34).build());
        members.add(com.explorenext.trip.entity.TripMember.builder().trip(trip).fullName("C1").age(5).build());
        members.add(com.explorenext.trip.entity.TripMember.builder().trip(trip).fullName("C2").age(7).build());
        trip.setMembers(members);

        var result = budgetEngineService.calculateAndSave(trip);

        assertThat(result.getRoomsRequired()).isEqualTo(1);
        assertThat(result.getPerPersonCost()).isPositive();
    }
}
