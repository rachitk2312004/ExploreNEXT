package com.explorenext.booking.dto.response;

import lombok.*;

import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BusOperatorDetailResponse {
    private BusOperatorResponse operator;
    private List<BusRouteResponse> routes;
    private List<BusResponse> fleet;
}
