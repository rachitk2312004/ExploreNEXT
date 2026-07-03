package com.explorenext.booking.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class RouteStopResponse {
    private String name;
    private Double lat;
    private Double lng;
}
