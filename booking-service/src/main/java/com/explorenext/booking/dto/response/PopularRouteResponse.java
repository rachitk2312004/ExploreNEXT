package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PopularRouteResponse {
    private String origin;
    private String destination;
    private long tripCount;
    private BigDecimal revenue;
}
