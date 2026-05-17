package com.explorenext.trip.service;

import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.dto.response.BudgetAnalysisResponse;
import com.explorenext.trip.dto.response.OptimizationOptionResponse;
import com.explorenext.trip.entity.*;
import com.explorenext.trip.enums.BudgetType;
import com.explorenext.trip.repository.BudgetEstimationRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BudgetEngineService {
    private final AppProperties props;
    private final BudgetEstimationRepository budgetRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public BudgetAnalysisResponse calculateAndSave(Trip trip) {
        int nights = (int) Math.max(0, ChronoUnit.DAYS.between(trip.getStartDate(), trip.getEndDate()));
        int days = nights + 1;
        int travelers = Math.max(1, trip.getMemberCount());
        List<TripMember> memberList = trip.getMembers() != null ? new ArrayList<>(trip.getMembers()) : List.of();

        BudgetRoomAllocator.StayPlan stayPlan =
                BudgetRoomAllocator.planStay(memberList, travelers, trip.getBudgetType());
        BudgetTransportCalculator.TransportPlan transportPlan =
                BudgetTransportCalculator.compute(trip, travelers, props);

        BigDecimal transport = transportPlan.totalCost();
        BigDecimal stay = stayCost(trip.getBudgetType(), nights, stayPlan, travelers);
        BigDecimal food = props.getBudget().getFoodPerPersonPerDay()
                .multiply(BigDecimal.valueOf(travelers))
                .multiply(BigDecimal.valueOf(days));
        BigDecimal entry = entryFees(trip);

        BigDecimal subtotal = transport.add(stay).add(food).add(entry);
        BigDecimal buffer = subtotal.multiply(BigDecimal.valueOf(props.getBudget().getEmergencyBufferPercent()))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(buffer);

        boolean within = total.compareTo(trip.getBudgetAmount()) <= 0;
        List<OptimizationOptionResponse> options = within
                ? List.of()
                : buildOptimizationOptions(trip, total, transport, stay, food, entry, stayPlan);

        int paying = Math.max(1, travelers);
        BigDecimal perPerson = total.divide(BigDecimal.valueOf(paying), 2, RoundingMode.HALF_UP);

        BudgetEstimation est = trip.getBudgetEstimation();
        if (est == null) {
            est = BudgetEstimation.builder().trip(trip).build();
            trip.setBudgetEstimation(est);
        }
        est.setTransportCost(transport);
        est.setStayCost(stay);
        est.setFoodCost(food);
        est.setEntryFees(entry);
        est.setPetrolCost(transportPlan.petrolCost());
        est.setRentalCost(transportPlan.rentalCost());
        est.setTollCost(transportPlan.tollCost());
        est.setParkingCost(transportPlan.parkingCost());
        est.setEmergencyBuffer(buffer);
        est.setTotalCost(total);
        est.setBreakdownJson(writeBreakdown(stayPlan, transportPlan, perPerson, paying));
        try {
            est.setOptimizationOptionsJson(objectMapper.writeValueAsString(options));
        } catch (JsonProcessingException ignored) {
            est.setOptimizationOptionsJson("[]");
        }
        budgetRepository.save(est);

        trip.setTotalEstimatedCost(total);
        trip.setBudgetRemaining(trip.getBudgetAmount().subtract(total));
        trip.setWithinBudget(within);

        return buildResponse(trip, transport, stay, food, entry, transportPlan, buffer, total, within, options,
                stayPlan, perPerson, paying);
    }

    private BudgetAnalysisResponse buildResponse(
            Trip trip,
            BigDecimal transport,
            BigDecimal stay,
            BigDecimal food,
            BigDecimal entry,
            BudgetTransportCalculator.TransportPlan transportPlan,
            BigDecimal buffer,
            BigDecimal total,
            boolean within,
            List<OptimizationOptionResponse> options,
            BudgetRoomAllocator.StayPlan stayPlan,
            BigDecimal perPerson,
            int paying) {
        return BudgetAnalysisResponse.builder()
                .budgetAmount(trip.getBudgetAmount())
                .totalCost(total)
                .budgetRemaining(trip.getBudgetAmount().subtract(total))
                .withinBudget(within)
                .transportCost(transport)
                .stayCost(stay)
                .foodCost(food)
                .entryFees(entry)
                .petrolCost(transportPlan.petrolCost())
                .rentalCost(transportPlan.rentalCost())
                .tollCost(transportPlan.tollCost())
                .parkingCost(transportPlan.parkingCost())
                .emergencyBuffer(buffer)
                .optimizationOptions(options)
                .travelerCount(paying)
                .perPersonCost(perPerson)
                .transportPerPerson(transportPlan.perPerson())
                .stayPerPerson(stay.divide(BigDecimal.valueOf(paying), 2, RoundingMode.HALF_UP))
                .foodPerPerson(food.divide(BigDecimal.valueOf(paying), 2, RoundingMode.HALF_UP))
                .roomsRequired(stayPlan.roomsRequired())
                .stayPlanNote(stayPlan.planningNote())
                .transportPlanNote(transportPlan.vehicleLabel())
                .build();
    }

    private String writeBreakdown(
            BudgetRoomAllocator.StayPlan stayPlan,
            BudgetTransportCalculator.TransportPlan transportPlan,
            BigDecimal perPerson,
            int paying) {
        Map<String, Object> map = new HashMap<>();
        map.put("roomsRequired", stayPlan.roomsRequired());
        map.put("stayPlanNote", stayPlan.planningNote());
        map.put("roomTypeLabel", stayPlan.roomTypeLabel());
        map.put("transportPlanNote", transportPlan.vehicleLabel());
        map.put("vehicleSeats", transportPlan.vehicleSeats());
        map.put("perPersonCost", perPerson);
        map.put("travelerCount", paying);
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private BigDecimal stayCost(BudgetType type, int nights, BudgetRoomAllocator.StayPlan plan, int travelers) {
        int n = Math.max(1, nights);
        if (type == BudgetType.LOW) {
            return props.getBudget().getStayPerPersonPerNightLow()
                    .multiply(BigDecimal.valueOf(travelers))
                    .multiply(BigDecimal.valueOf(n));
        }
        BigDecimal perNightPerRoom = switch (type) {
            case LUXURY -> props.getBudget().getStayPerNightLuxury();
            default -> props.getBudget().getStayPerNightMedium();
        };
        return perNightPerRoom.multiply(BigDecimal.valueOf(plan.roomsRequired())).multiply(BigDecimal.valueOf(n));
    }

    private BigDecimal entryFees(Trip trip) {
        return trip.getItineraryDays().stream()
                .flatMap(d -> d.getPlaces().stream())
                .map(p -> p.getEntryFee() != null ? p.getEntryFee() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<OptimizationOptionResponse> buildOptimizationOptions(
            Trip trip,
            BigDecimal total,
            BigDecimal transport,
            BigDecimal stay,
            BigDecimal food,
            BigDecimal entry,
            BudgetRoomAllocator.StayPlan stayPlan) {
        BigDecimal over = total.subtract(trip.getBudgetAmount());
        var list = new ArrayList<OptimizationOptionResponse>();

        if (trip.getBudgetType() != BudgetType.LOW) {
            list.add(OptimizationOptionResponse.builder()
                    .code("REDUCE_STAY")
                    .title("Choose budget accommodation")
                    .description("Switch to hostel / 4–6 bed shared rooms (partner listings). "
                            + "Current plan: " + stayPlan.planningNote())
                    .estimatedSavings(stay.multiply(new BigDecimal("0.35")).min(over))
                    .build());
        }
        list.add(OptimizationOptionResponse.builder()
                .code("FEWER_PLACES")
                .title("Reduce paid attractions")
                .description("Drop or replace high entry-fee stops.")
                .estimatedSavings(entry.min(over))
                .build());
        list.add(OptimizationOptionResponse.builder()
                .code("PUBLIC_TRANSPORT")
                .title("Use bus or train")
                .description("Replace rental/taxi with public transport where possible.")
                .estimatedSavings(transport.multiply(new BigDecimal("0.35")).min(over))
                .build());
        list.add(OptimizationOptionResponse.builder()
                .code("MEAL_BUDGET")
                .title("Local eateries")
                .description("Target street food and local dhabas instead of restaurants.")
                .estimatedSavings(food.multiply(new BigDecimal("0.20")).min(over))
                .build());
        return list;
    }
}
