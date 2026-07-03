package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.SeatDefinitionRequest;
import com.explorenext.booking.dto.response.RouteStopResponse;
import com.explorenext.booking.dto.response.SeatDefinitionResponse;
import com.explorenext.booking.enums.SeatClass;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BusSeatLayoutHelper {
    private final ObjectMapper objectMapper;

    public String toJson(List<SeatDefinitionRequest> seats) {
        if (seats == null || seats.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(seats);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid seat layout");
        }
    }

    public List<RouteStopResponse> parseStops(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<RouteStopResponse>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public String stopsToJson(List<?> stops) {
        if (stops == null || stops.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(stops);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid stops");
        }
    }

    public List<SeatDefinitionResponse> parse(String json, Set<String> booked) {
        if (json == null || json.isBlank()) return List.of();
        try {
            List<Map<String, Object>> raw = objectMapper.readValue(json, new TypeReference<>() {});
            return raw.stream().map(m -> SeatDefinitionResponse.builder()
                    .number((String) m.get("number"))
                    .row(((Number) m.getOrDefault("row", 0)).intValue())
                    .col(((Number) m.getOrDefault("col", 0)).intValue())
                    .seatClass(m.get("seatClass") != null ? SeatClass.valueOf(m.get("seatClass").toString()) : SeatClass.SEATER)
                    .window(Boolean.TRUE.equals(m.get("window")))
                    .ladies(Boolean.TRUE.equals(m.get("ladies")))
                    .reserved(Boolean.TRUE.equals(m.get("reserved")))
                    .booked(booked != null && booked.contains(m.get("number")))
                    .build()).collect(Collectors.toList());
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<SeatDefinitionRequest> defaultLayout(int capacity, String layoutType) {
        List<SeatDefinitionRequest> seats = new ArrayList<>();
        int cols = "TWO_BY_ONE".equals(layoutType) ? 3 : 4;
        int rows = (int) Math.ceil((double) capacity / cols);
        int n = 1;
        for (int r = 1; r <= rows && n <= capacity; r++) {
            for (int c = 1; c <= cols && n <= capacity; c++) {
                seats.add(SeatDefinitionRequest.builder()
                        .number(String.valueOf(n))
                        .row(r).col(c)
                        .seatClass(SeatClass.SEATER)
                        .window(c == 1 || c == cols)
                        .build());
                n++;
            }
        }
        return seats;
    }
}
